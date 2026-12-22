package com.notiflow.timeline.application;

import com.notiflow.delivery.application.DeliveryHistory;
import com.notiflow.delivery.application.DeliveryHistory.Attempt;
import com.notiflow.notifications.application.NotificationHistory;
import com.notiflow.notifications.application.NotificationHistory.Entry;
import com.notiflow.shared.Channel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class Timeline {

    private final NotificationHistory notifications;
    private final DeliveryHistory deliveries;

    Timeline(NotificationHistory notifications, DeliveryHistory deliveries) {
        this.notifications = notifications;
        this.deliveries = deliveries;
    }

    public List<Entry> list(UUID businessId, Channel channel, String status, int page, int size) {
        return notifications.list(businessId, channel, status, page, size);
    }

    public Details details(UUID businessId, UUID notificationId) {
        Entry notification = notifications.get(businessId, notificationId);
        return new Details(notification, deliveries.attempts(notificationId));
    }

    public record Details(Entry notification, List<Attempt> attempts) {
    }
}
