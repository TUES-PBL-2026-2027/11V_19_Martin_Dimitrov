package com.notiflow.timeline.application;

import com.notiflow.delivery.application.DeliveryHistory;
import com.notiflow.delivery.application.DeliveryHistory.Attempt;
import com.notiflow.notifications.application.NotificationHistory;
import com.notiflow.notifications.application.NotificationHistory.Entry;
import com.notiflow.notifications.application.NotificationHistory.StatusCount;
import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class Timeline {

    private static final Duration DEFAULT_PERIOD = Duration.ofDays(30);

    private final NotificationHistory notifications;
    private final DeliveryHistory deliveries;
    private final Clock clock;

    Timeline(NotificationHistory notifications, DeliveryHistory deliveries, Clock clock) {
        this.notifications = notifications;
        this.deliveries = deliveries;
        this.clock = clock;
    }

    public List<Entry> list(UUID businessId, Channel channel, String status, int page, int size) {
        return notifications.list(businessId, channel, status, page, size);
    }

    public Details details(UUID businessId, UUID notificationId) {
        Entry notification = notifications.get(businessId, notificationId);
        return new Details(notification, deliveries.attempts(notificationId));
    }

    /** Without a period, counts the last 30 days. */
    public List<StatusCount> statistics(UUID businessId, Instant from, Instant to) {
        Instant end = to == null ? clock.instant() : to;
        Instant start = from == null ? end.minus(DEFAULT_PERIOD) : from;
        if (!start.isBefore(end)) {
            throw new InvalidRequestException("The start of the period must be before its end");
        }
        return notifications.count(businessId, start, end);
    }

    public record Details(Entry notification, List<Attempt> attempts) {
    }
}
