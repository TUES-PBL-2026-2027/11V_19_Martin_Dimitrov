package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.application.port.InboxRepository;
import com.notiflow.notifications.domain.InboxMessage;
import org.springframework.stereotype.Repository;

@Repository
class JpaInboxRepository implements InboxRepository {

    private final InboxMessageJpaRepository messages;
    private final NotificationJpaRepository notifications;

    JpaInboxRepository(InboxMessageJpaRepository messages, NotificationJpaRepository notifications) {
        this.messages = messages;
        this.notifications = notifications;
    }

    @Override
    public void save(InboxMessage message) {
        messages.save(new InboxMessageEntity(message, notifications.getReferenceById(message.notificationId())));
    }
}
