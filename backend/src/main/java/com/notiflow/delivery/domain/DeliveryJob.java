package com.notiflow.delivery.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** A worker owns a job only while the job has the lease token of that worker. */
public record DeliveryJob(UUID id, UUID notificationId, int attemptCount, Instant nextAttemptAt,
                          UUID leaseToken, Instant leaseUntil, Instant completedAt) {

    public static DeliveryJob queue(UUID notificationId, Instant now) {
        return new DeliveryJob(UUID.randomUUID(), notificationId, 0, now, null, null, null);
    }

    public DeliveryJob claim(Instant now, Duration lease) {
        if (leaseToken != null || completedAt != null) {
            throw new IllegalStateException("The job is already claimed or completed");
        }
        return new DeliveryJob(id, notificationId, attemptCount + 1, nextAttemptAt,
                UUID.randomUUID(), now.plus(lease), null);
    }

    public boolean isOwnedBy(UUID token) {
        return token.equals(leaseToken);
    }

    public DeliveryJob retryAt(Instant time) {
        return new DeliveryJob(id, notificationId, attemptCount, time, null, null, null);
    }

    public DeliveryJob complete(Instant now) {
        return new DeliveryJob(id, notificationId, attemptCount, nextAttemptAt, null, null, now);
    }
}
