package com.notiflow.notifications.application;

import com.notiflow.shared.Channel;

import java.util.UUID;

/** Lets the delivery module read a queued notification and move it through its statuses. */
public interface NotificationDelivery {

    OutboundNotification startSending(UUID notificationId);

    void markSent(UUID notificationId);

    void markRetrying(UUID notificationId);

    void markFailed(UUID notificationId);

    record OutboundNotification(UUID businessId, Channel channel, String recipient, String subject, String body) {
    }
}
