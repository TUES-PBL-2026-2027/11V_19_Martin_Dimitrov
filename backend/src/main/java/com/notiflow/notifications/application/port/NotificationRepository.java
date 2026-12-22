package com.notiflow.notifications.application.port;

import com.notiflow.notifications.domain.Notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    void save(Notification notification);

    Notification get(UUID id);

    Optional<Notification> find(UUID businessId, UUID id);

    List<Notification> findByRequest(UUID requestId);
}
