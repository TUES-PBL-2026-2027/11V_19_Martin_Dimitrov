package com.notiflow.notifications.application;

import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.event.NotificationStatusChanged;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;
import java.util.function.UnaryOperator;

@Service
@Transactional
class TrackDelivery implements NotificationDelivery {

    private final NotificationRepository notifications;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    TrackDelivery(NotificationRepository notifications, ApplicationEventPublisher events, Clock clock) {
        this.notifications = notifications;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public OutboundNotification startSending(UUID notificationId) {
        Notification sending = update(notificationId, notification -> notification.startSending(clock.instant()));
        return new OutboundNotification(sending.businessId(), sending.channel(), sending.target().recipient(),
                sending.message().subject(), sending.message().body());
    }

    @Override
    public void markSent(UUID notificationId) {
        update(notificationId, notification -> notification.markSent(clock.instant()));
    }

    @Override
    public void markRetrying(UUID notificationId) {
        update(notificationId, notification -> notification.markRetrying(clock.instant()));
    }

    @Override
    public void markFailed(UUID notificationId) {
        update(notificationId, notification -> notification.markFailed(clock.instant()));
    }

    private Notification update(UUID notificationId, UnaryOperator<Notification> transition) {
        Notification updated = transition.apply(notifications.get(notificationId));
        notifications.save(updated);
        events.publishEvent(NotificationStatusChanged.of(updated));
        return updated;
    }
}
