package com.notiflow.delivery.domain;

import java.time.Instant;
import java.util.UUID;

public record DeliveryAttempt(UUID id, UUID notificationId, int attemptNumber, DeliveryResult result,
                              Instant attemptedAt) {
}
