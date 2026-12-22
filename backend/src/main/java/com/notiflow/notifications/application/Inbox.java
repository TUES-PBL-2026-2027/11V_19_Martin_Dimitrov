package com.notiflow.notifications.application;

import com.notiflow.notifications.application.port.InboxRepository;
import com.notiflow.notifications.domain.InboxMessage;
import com.notiflow.shared.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class Inbox {

    private final InboxRepository messages;
    private final Clock clock;

    Inbox(InboxRepository messages, Clock clock) {
        this.messages = messages;
        this.clock = clock;
    }

    /** Newest messages first. */
    public List<InboxMessage> list(UUID businessId, String recipient, int page, int size) {
        return messages.findByRecipient(businessId, recipient, page, size);
    }

    @Transactional
    public InboxMessage markRead(UUID businessId, UUID messageId) {
        return markRead(messages.find(businessId, messageId));
    }

    @Transactional
    public InboxMessage markReadBy(String recipient, UUID businessId, UUID messageId) {
        return markRead(messages.find(businessId, messageId)
                .filter(message -> message.recipient().equals(recipient)));
    }

    private InboxMessage markRead(Optional<InboxMessage> message) {
        InboxMessage read = message.orElseThrow(() -> new NotFoundException("Message not found"))
                .markRead(clock.instant());
        messages.save(read);
        return read;
    }
}
