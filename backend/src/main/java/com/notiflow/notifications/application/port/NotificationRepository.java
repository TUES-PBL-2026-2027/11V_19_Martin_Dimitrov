package com.notiflow.notifications.application.port;

import com.notiflow.notifications.domain.Notification;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository {

    void save(Notification notification);

    List<Notification> findByRequest(UUID requestId);
}
