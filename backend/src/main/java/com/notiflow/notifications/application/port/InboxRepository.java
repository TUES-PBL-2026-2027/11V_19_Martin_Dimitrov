package com.notiflow.notifications.application.port;

import com.notiflow.notifications.domain.InboxMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InboxRepository {

    void save(InboxMessage message);

    Optional<InboxMessage> find(UUID businessId, UUID id);

    List<InboxMessage> findByRecipient(UUID businessId, String recipient, int page, int size);
}
