package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.application.NotificationHistory.StatusCount;
import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.shared.Channel;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JpaNotificationRepository implements NotificationRepository {

    private final NotificationJpaRepository notifications;
    private final NotificationRequestJpaRepository requests;

    JpaNotificationRepository(NotificationJpaRepository notifications, NotificationRequestJpaRepository requests) {
        this.notifications = notifications;
        this.requests = requests;
    }

    @Override
    public void save(Notification notification) {
        notifications.save(new NotificationEntity(notification, requests.getReferenceById(notification.requestId())));
    }

    @Override
    public Notification get(UUID id) {
        return notifications.findById(id).orElseThrow().toDomain();
    }

    @Override
    public Optional<Notification> find(UUID businessId, UUID id) {
        return notifications.findByRequestBusinessIdAndId(businessId, id).map(NotificationEntity::toDomain);
    }

    @Override
    public List<Notification> findByRequest(UUID requestId) {
        return notifications.findByRequestId(requestId).stream().map(NotificationEntity::toDomain).toList();
    }

    @Override
    public List<Notification> search(UUID businessId, Channel channel, NotificationStatus status, int page, int size) {
        return notifications.search(businessId, channel, status, PageRequest.of(page, size)).stream()
                .map(NotificationEntity::toDomain)
                .toList();
    }

    @Override
    public List<StatusCount> count(UUID businessId, Instant from, Instant to) {
        return notifications.count(businessId, from, to);
    }
}
