package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.domain.NotificationRequest;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_requests")
class NotificationRequestEntity {

    @Id
    UUID id;
    UUID businessId;
    String idempotencyKey;
    String requestHash;
    Instant createdAt;

    NotificationRequest toDomain() {
        return new NotificationRequest(id, businessId, idempotencyKey, requestHash, createdAt);
    }
}
