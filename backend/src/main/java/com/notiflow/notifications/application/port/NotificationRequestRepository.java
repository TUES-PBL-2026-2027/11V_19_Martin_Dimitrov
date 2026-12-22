package com.notiflow.notifications.application.port;

import com.notiflow.notifications.domain.NotificationRequest;

import java.util.UUID;

public interface NotificationRequestRepository {

    /**
     * Returns false if the business already used this idempotency key.
     * Waits for a parallel transaction that is inserting the same key.
     */
    boolean insertIfAbsent(NotificationRequest request);

    NotificationRequest get(UUID businessId, String idempotencyKey);
}
