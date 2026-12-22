package com.notiflow.delivery.application;

import com.notiflow.delivery.application.port.DeliveryAttemptRepository;
import com.notiflow.delivery.application.port.DeliveryJobRepository;
import com.notiflow.delivery.domain.DeliveryAttempt;
import com.notiflow.delivery.domain.DeliveryJob;
import com.notiflow.delivery.domain.DeliveryResult;
import com.notiflow.delivery.domain.DeliveryResult.Outcome;
import com.notiflow.notifications.application.NotificationDelivery;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

class DeliveryQueueTest {

    static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    static final Duration LEASE = Duration.ofMinutes(2);
    static final UUID NOTIFICATION_ID = UUID.randomUUID();

    final DeliveryJobRepository jobs = mock();
    final DeliveryAttemptRepository attempts = mock();
    final NotificationDelivery notifications = mock();
    final DeliveryQueue queue = new DeliveryQueue(jobs, attempts, notifications, Clock.fixed(NOW, ZoneOffset.UTC),
            new DeliveryProperties(LEASE, List.of(Duration.ofSeconds(30))));

    @Test
    void claimingLeasesTheJobAndStartsSending() {
        when(jobs.lockNextDue(NOW)).thenReturn(Optional.of(DeliveryJob.queue(NOTIFICATION_ID, NOW)));

        DeliveryQueue.ClaimedJob claimed = queue.claimNext().orElseThrow();

        DeliveryJob saved = savedJob();
        assertThat(saved.leaseToken()).isEqualTo(claimed.leaseToken());
        assertThat(saved.leaseUntil()).isEqualTo(NOW.plus(LEASE));
        verify(notifications).startSending(NOTIFICATION_ID);
    }

    @Test
    void successCompletesTheJob() {
        finish(leased(1), DeliveryResult.sent());

        assertThat(savedJob().completedAt()).isEqualTo(NOW);
        assertThat(savedAttempt().result().outcome()).isEqualTo(Outcome.SENT);
        verify(notifications).markSent(NOTIFICATION_ID);
    }

    @Test
    void aTemporaryFailureIsRetriedAfterTheDelay() {
        finish(leased(1), DeliveryResult.temporaryFailure("HTTP 500"));

        assertThat(savedJob().completedAt()).isNull();
        assertThat(savedJob().nextAttemptAt()).isEqualTo(NOW.plusSeconds(30));
        assertThat(savedAttempt().attemptNumber()).isEqualTo(1);
        verify(notifications).markRetrying(NOTIFICATION_ID);
    }

    @Test
    void theLastTemporaryFailureIsFinal() {
        finish(leased(2), DeliveryResult.temporaryFailure("HTTP 500"));

        assertThat(savedJob().completedAt()).isEqualTo(NOW);
        verify(notifications).markFailed(NOTIFICATION_ID);
    }

    @Test
    void aPermanentFailureIsNotRetried() {
        finish(leased(1), DeliveryResult.permanentFailure("HTTP 400"));

        assertThat(savedJob().completedAt()).isEqualTo(NOW);
        verify(notifications).markFailed(NOTIFICATION_ID);
    }

    @Test
    void aResultWithoutTheLeaseIsIgnored() {
        DeliveryJob job = leased(1);
        when(jobs.lock(job.id())).thenReturn(job);

        queue.finish(new DeliveryQueue.ClaimedJob(job.id(), UUID.randomUUID(), null), DeliveryResult.sent());

        verify(jobs, never()).save(any());
        verifyNoInteractions(attempts, notifications);
    }

    @Test
    void anExpiredLeaseCountsAsATemporaryFailure() {
        when(jobs.lockNextExpired(NOW)).thenReturn(Optional.of(leased(1)));

        assertThat(queue.releaseNextExpired()).isTrue();

        assertThat(savedJob().leaseToken()).isNull();
        assertThat(savedAttempt().result().outcome()).isEqualTo(Outcome.LEASE_EXPIRED);
        verify(notifications).markRetrying(NOTIFICATION_ID);
    }

    @Test
    void anExpiredLeaseOfTheLastAttemptFails() {
        when(jobs.lockNextExpired(NOW)).thenReturn(Optional.of(leased(2)));

        queue.releaseNextExpired();

        verify(notifications).markFailed(NOTIFICATION_ID);
    }

    private void finish(DeliveryJob job, DeliveryResult result) {
        when(jobs.lock(job.id())).thenReturn(job);
        queue.finish(new DeliveryQueue.ClaimedJob(job.id(), job.leaseToken(), null), result);
    }

    private static DeliveryJob leased(int attemptCount) {
        return new DeliveryJob(UUID.randomUUID(), NOTIFICATION_ID, attemptCount, NOW, UUID.randomUUID(), NOW, null);
    }

    private DeliveryJob savedJob() {
        ArgumentCaptor<DeliveryJob> saved = ArgumentCaptor.captor();
        verify(jobs).save(saved.capture());
        return saved.getValue();
    }

    private DeliveryAttempt savedAttempt() {
        ArgumentCaptor<DeliveryAttempt> saved = ArgumentCaptor.captor();
        verify(attempts).save(saved.capture());
        return saved.getValue();
    }
}
