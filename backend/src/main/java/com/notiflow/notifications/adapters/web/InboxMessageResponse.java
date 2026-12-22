package com.notiflow.notifications.adapters.web;

import com.notiflow.notifications.domain.InboxMessage;

import java.time.Instant;
import java.util.UUID;

record InboxMessageResponse(UUID id, String recipient, String subject, String body, Instant readAt,
                            Instant createdAt) {

    static InboxMessageResponse from(InboxMessage message) {
        return new InboxMessageResponse(message.id(), message.recipient(), message.message().subject(),
                message.message().body(), message.readAt(), message.createdAt());
    }
}
