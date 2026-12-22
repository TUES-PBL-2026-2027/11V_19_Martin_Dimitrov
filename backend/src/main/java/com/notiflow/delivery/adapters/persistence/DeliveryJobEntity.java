package com.notiflow.delivery.adapters.persistence;

import com.notiflow.delivery.domain.DeliveryJob;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "delivery_jobs")
class DeliveryJobEntity {

    @Id
    private UUID id;
    private UUID notificationId;
    private int attemptCount;
    private Instant nextAttemptAt;
    private UUID leaseToken;
    private Instant leaseUntil;
    private Instant completedAt;

    protected DeliveryJobEntity() {
    }

    DeliveryJobEntity(DeliveryJob job) {
        id = job.id();
        notificationId = job.notificationId();
        attemptCount = job.attemptCount();
        nextAttemptAt = job.nextAttemptAt();
        leaseToken = job.leaseToken();
        leaseUntil = job.leaseUntil();
        completedAt = job.completedAt();
    }

    DeliveryJob toDomain() {
        return new DeliveryJob(id, notificationId, attemptCount, nextAttemptAt, leaseToken, leaseUntil, completedAt);
    }
}
