package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.application.port.InboxRepository;
import com.notiflow.notifications.domain.InboxMessage;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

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

    @Override
    public Optional<InboxMessage> find(UUID businessId, UUID id) {
        return messages.find(businessId, id).map(InboxMessageEntity::toDomain);
    }

    @Override
    public List<InboxMessage> findByRecipient(UUID businessId, String recipient, int page, int size) {
        return messages.findByRecipient(businessId, recipient, PageRequest.of(page, size)).stream()
                .map(InboxMessageEntity::toDomain)
                .toList();
    }
}
