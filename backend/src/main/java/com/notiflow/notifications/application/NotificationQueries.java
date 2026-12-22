package com.notiflow.notifications.application;

import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.shared.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class NotificationQueries {

    private final NotificationRepository notifications;

    NotificationQueries(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public Notification get(UUID businessId, UUID id) {
        return notifications.find(businessId, id)
                .orElseThrow(() -> new NotFoundException("Notification not found"));
    }
}
