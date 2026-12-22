package com.notiflow.delivery.application;

import com.notiflow.delivery.application.port.DeliveryAttemptRepository;
import com.notiflow.delivery.application.port.DeliveryJobRepository;
import com.notiflow.delivery.domain.DeliveryAttempt;
import com.notiflow.delivery.domain.DeliveryJob;
import com.notiflow.delivery.domain.DeliveryResult;
import com.notiflow.delivery.domain.DeliveryResult.Outcome;
import com.notiflow.delivery.domain.RetryPolicy;
import com.notiflow.notifications.application.NotificationDelivery;
import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class DeliveryQueue {

    private static final Logger log = LoggerFactory.getLogger(DeliveryQueue.class);

    private final DeliveryJobRepository jobs;
    private final DeliveryAttemptRepository attempts;
    private final NotificationDelivery notifications;
    private final Clock clock;
    private final Duration lease;
    private final RetryPolicy retryPolicy;

    DeliveryQueue(DeliveryJobRepository jobs, DeliveryAttemptRepository attempts, NotificationDelivery notifications,
                  Clock clock, DeliveryProperties properties) {
        this.jobs = jobs;
        this.attempts = attempts;
        this.notifications = notifications;
        this.clock = clock;
        this.lease = properties.lease();
        this.retryPolicy = new RetryPolicy(properties.retryDelays());
    }

    public Optional<ClaimedJob> claimNext() {
        Instant now = clock.instant();
        return jobs.lockNextDue(now).map(job -> {
            DeliveryJob claimed = job.claim(now, lease);
            jobs.save(claimed);
            return new ClaimedJob(claimed.id(), claimed.leaseToken(),
                    notifications.startSending(claimed.notificationId()));
        });
    }

    /** Ignores the result if the worker has lost its lease. */
    public void finish(ClaimedJob claimed, DeliveryResult result) {
        DeliveryJob job = jobs.lock(claimed.jobId());
        if (job.isOwnedBy(claimed.leaseToken())) {
            record(job, result);
        } else {
            log.warn("Ignored the late result {} of delivery job {}", result.outcome(), job.id());
        }
    }

    /** Counts the attempt of a lost worker as a temporary failure. Returns false if there was none. */
    public boolean releaseNextExpired() {
        Optional<DeliveryJob> expired = jobs.lockNextExpired(clock.instant());
        expired.ifPresent(job -> record(job, DeliveryResult.leaseExpired()));
        return expired.isPresent();
    }

    private void record(DeliveryJob job, DeliveryResult result) {
        Instant now = clock.instant();
        attempts.save(new DeliveryAttempt(
                UUID.randomUUID(), job.notificationId(), job.attemptCount(), result, now));
        if (result.outcome() == Outcome.SENT) {
            notifications.markSent(job.notificationId());
            jobs.save(job.complete(now));
            return;
        }
        Optional<Duration> delay = result.outcome() == Outcome.PERMANENT_FAILURE
                ? Optional.empty() : retryPolicy.delayAfter(job.attemptCount());
        if (delay.isPresent()) {
            notifications.markRetrying(job.notificationId());
            jobs.save(job.retryAt(now.plus(delay.get())));
        } else {
            notifications.markFailed(job.notificationId());
            jobs.save(job.complete(now));
        }
    }

    public record ClaimedJob(UUID jobId, UUID leaseToken, OutboundNotification notification) {
    }
}
