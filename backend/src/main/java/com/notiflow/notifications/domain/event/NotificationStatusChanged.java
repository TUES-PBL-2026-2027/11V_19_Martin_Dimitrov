package com.notiflow.notifications.domain.event;

import com.notiflow.notifications.domain.Notification;
import com.notiflow.shared.Channel;

import java.time.Instant;
import java.util.UUID;

public record NotificationStatusChanged(UUID businessId, UUID notificationId, Channel channel, String status,
                                        Instant changedAt) {

    public static NotificationStatusChanged of(Notification notification) {
        return new NotificationStatusChanged(notification.businessId(), notification.id(), notification.channel(),
                notification.status().name(), notification.updatedAt());
    }
}
