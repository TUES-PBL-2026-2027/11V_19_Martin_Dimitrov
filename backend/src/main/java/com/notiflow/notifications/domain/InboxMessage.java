package com.notiflow.notifications.domain;

import java.time.Instant;
import java.util.UUID;

public record InboxMessage(UUID id, UUID notificationId, String recipient, Message message, Instant readAt,
                           Instant createdAt) {

    public static InboxMessage of(Notification notification) {
        return new InboxMessage(UUID.randomUUID(), notification.id(), notification.target().recipient(),
                notification.message(), null, notification.createdAt());
    }

    public InboxMessage markRead(Instant now) {
        return readAt != null ? this : new InboxMessage(id, notificationId, recipient, message, now, createdAt);
    }
}
