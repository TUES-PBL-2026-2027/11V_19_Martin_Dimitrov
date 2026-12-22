package com.notiflow.notifications.domain;

import java.time.Instant;
import java.util.UUID;

public record NotificationRequest(UUID id, UUID businessId, String idempotencyKey, String requestHash,
                                  Instant createdAt) {
}
