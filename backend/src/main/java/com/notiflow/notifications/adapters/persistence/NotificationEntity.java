package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.domain.Message;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.notifications.domain.Target;
import com.notiflow.shared.Channel;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
class NotificationEntity {

    @Id
    private UUID id;
    @ManyToOne
    @JoinColumn(name = "request_id")
    private NotificationRequestEntity request;
    private UUID templateId;
    @Enumerated(EnumType.STRING)
    private Channel channel;
    private String recipient;
    private String renderedSubject;
    private String renderedBody;
    @Enumerated(EnumType.STRING)
    private NotificationStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    protected NotificationEntity() {
    }

    NotificationEntity(Notification notification, NotificationRequestEntity request) {
        this.request = request;
        id = notification.id();
        templateId = notification.templateId();
        channel = notification.channel();
        recipient = notification.target().recipient();
        renderedSubject = notification.message().subject();
        renderedBody = notification.message().body();
        status = notification.status();
        createdAt = notification.createdAt();
        updatedAt = notification.updatedAt();
    }

    Notification toDomain() {
        return new Notification(id, request.id, request.businessId, templateId, new Target(channel, recipient),
                new Message(renderedSubject, renderedBody), status, createdAt, updatedAt);
    }
}
