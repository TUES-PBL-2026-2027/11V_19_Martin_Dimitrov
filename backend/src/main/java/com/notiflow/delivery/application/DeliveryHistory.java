package com.notiflow.delivery.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Read access to the delivery attempts for other modules. The caller checks who owns the notification. */
public interface DeliveryHistory {

    /** Oldest first. */
    List<Attempt> attempts(UUID notificationId);

    record Attempt(int number, String outcome, String error, Instant attemptedAt) {
    }
}
