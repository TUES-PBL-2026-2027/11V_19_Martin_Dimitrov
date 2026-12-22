package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.notifications.domain.Notification;
import org.springframework.stereotype.Repository;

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
}
