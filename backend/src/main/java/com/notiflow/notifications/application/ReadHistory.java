package com.notiflow.notifications.application;

import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
class ReadHistory implements NotificationHistory {

    private final NotificationRepository notifications;
    private final NotificationQueries queries;

    ReadHistory(NotificationRepository notifications, NotificationQueries queries) {
        this.notifications = notifications;
        this.queries = queries;
    }

    @Override
    public List<Entry> list(UUID businessId, Channel channel, String status, int page, int size) {
        return notifications.search(businessId, channel, parse(status), page, size).stream()
                .map(ReadHistory::toEntry)
                .toList();
    }

    @Override
    public Entry get(UUID businessId, UUID notificationId) {
        return toEntry(queries.get(businessId, notificationId));
    }

    @Override
    public List<StatusCount> count(UUID businessId, Instant from, Instant to) {
        return notifications.count(businessId, from, to);
    }

    private static NotificationStatus parse(String status) {
        if (status == null) {
            return null;
        }
        return Stream.of(NotificationStatus.values())
                .filter(value -> value.name().equals(status))
                .findFirst()
                .orElseThrow(() -> new InvalidRequestException("Unknown status"));
    }

    private static Entry toEntry(Notification notification) {
        return new Entry(notification.id(), notification.requestId(), notification.templateId(), notification.channel(),
                notification.target().recipient(), notification.message().subject(), notification.message().body(),
                notification.status().name(), notification.createdAt(), notification.updatedAt());
    }
}
