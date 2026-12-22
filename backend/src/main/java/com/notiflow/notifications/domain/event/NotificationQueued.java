package com.notiflow.notifications.domain.event;

import java.time.Instant;
import java.util.UUID;

public record NotificationQueued(UUID notificationId, Instant queuedAt) {
}
