package com.notiflow.delivery.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeliveryJobTest {

    static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    final DeliveryJob queued = DeliveryJob.queue(UUID.randomUUID(), NOW);
    final DeliveryJob claimed = queued.claim(NOW, Duration.ofMinutes(2));

    @Test
    void claimingCountsTheAttemptAndSetsTheLease() {
        assertThat(queued.attemptCount()).isZero();
        assertThat(claimed.attemptCount()).isEqualTo(1);
        assertThat(claimed.leaseUntil()).isEqualTo(NOW.plusSeconds(120));
        assertThat(claimed.isOwnedBy(claimed.leaseToken())).isTrue();
        assertThat(claimed.isOwnedBy(UUID.randomUUID())).isFalse();
    }

    @Test
    void aRetryReleasesTheLeaseAndGetsANewToken() {
        DeliveryJob retried = claimed.retryAt(NOW.plusSeconds(30));
        assertThat(retried.isOwnedBy(claimed.leaseToken())).isFalse();
        assertThat(retried.nextAttemptAt()).isEqualTo(NOW.plusSeconds(30));

        DeliveryJob claimedAgain = retried.claim(NOW, Duration.ofMinutes(2));
        assertThat(claimedAgain.attemptCount()).isEqualTo(2);
        assertThat(claimedAgain.isOwnedBy(claimed.leaseToken())).isFalse();
    }

    @Test
    void aClaimedOrCompletedJobCannotBeClaimed() {
        assertThatThrownBy(() -> claimed.claim(NOW, Duration.ofMinutes(2))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> claimed.complete(NOW).claim(NOW, Duration.ofMinutes(2)))
                .isInstanceOf(IllegalStateException.class);
    }
}
