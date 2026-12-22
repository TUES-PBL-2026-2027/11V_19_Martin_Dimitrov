package com.notiflow.delivery.application.port;

import com.notiflow.notifications.application.NotificationDelivery.OutboundNotification;
import com.notiflow.shared.Channel;

/** One strategy per external channel. */
public interface ChannelSender {

    Channel channel();

    /** @throws DeliveryException if the notification was not accepted */
    void send(OutboundNotification notification);
}
