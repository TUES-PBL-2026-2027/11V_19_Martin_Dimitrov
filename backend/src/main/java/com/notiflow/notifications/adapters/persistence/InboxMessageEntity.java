package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.domain.InboxMessage;
import com.notiflow.notifications.domain.Notification;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inbox_messages")
class InboxMessageEntity {

    @Id
    private UUID id;
    @OneToOne
    @JoinColumn(name = "notification_id")
    private NotificationEntity notification;
    private String recipient;
    private Instant readAt;
    private Instant createdAt;

    protected InboxMessageEntity() {
    }

    InboxMessageEntity(InboxMessage message, NotificationEntity notification) {
        this.notification = notification;
        id = message.id();
        recipient = message.recipient();
        readAt = message.readAt();
        createdAt = message.createdAt();
    }

    InboxMessage toDomain() {
        Notification sent = notification.toDomain();
        return new InboxMessage(id, sent.id(), recipient, sent.message(), readAt, createdAt);
    }
}
