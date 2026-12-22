package com.notiflow.delivery.adapters.persistence;

import com.notiflow.delivery.domain.DeliveryAttempt;
import com.notiflow.delivery.domain.DeliveryResult;
import com.notiflow.delivery.domain.DeliveryResult.Outcome;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "delivery_attempts")
class DeliveryAttemptEntity {

    @Id
    private UUID id;
    private UUID notificationId;
    private int attemptNumber;
    @Enumerated(EnumType.STRING)
    private Outcome outcome;
    private String errorMessage;
    private Instant attemptedAt;

    protected DeliveryAttemptEntity() {
    }

    DeliveryAttemptEntity(DeliveryAttempt attempt) {
        id = attempt.id();
        notificationId = attempt.notificationId();
        attemptNumber = attempt.attemptNumber();
        outcome = attempt.result().outcome();
        errorMessage = attempt.result().error();
        attemptedAt = attempt.attemptedAt();
    }

    DeliveryAttempt toDomain() {
        return new DeliveryAttempt(id, notificationId, attemptNumber, new DeliveryResult(outcome, errorMessage),
                attemptedAt);
    }
}
