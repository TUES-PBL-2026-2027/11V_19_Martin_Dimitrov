package com.notiflow.notifications.application;

import com.notiflow.notifications.application.port.InboxRepository;
import com.notiflow.notifications.domain.InboxMessage;
import com.notiflow.notifications.domain.Message;
import com.notiflow.shared.NotFoundException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InboxTest {

    static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    static final UUID BUSINESS_ID = UUID.randomUUID();

    final InboxRepository messages = mock();
    final Inbox inbox = new Inbox(messages, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void savesTheReadTime() {
        InboxMessage message = new InboxMessage(UUID.randomUUID(), UUID.randomUUID(), "user-1",
                new Message(null, "Hi"), null, Instant.EPOCH);
        when(messages.find(BUSINESS_ID, message.id())).thenReturn(Optional.of(message));

        InboxMessage read = inbox.markRead(BUSINESS_ID, message.id());

        assertThat(read.readAt()).isEqualTo(NOW);
        verify(messages).save(read);
    }

    @Test
    void aRecipientCanReadOnlyTheirOwnMessage() {
        InboxMessage message = new InboxMessage(UUID.randomUUID(), UUID.randomUUID(), "user-1",
                new Message(null, "Hi"), null, Instant.EPOCH);
        when(messages.find(BUSINESS_ID, message.id())).thenReturn(Optional.of(message));

        assertThatThrownBy(() -> inbox.markReadBy("user-2", BUSINESS_ID, message.id()))
                .isInstanceOf(NotFoundException.class);
        verify(messages, never()).save(any());
        assertThat(inbox.markReadBy("user-1", BUSINESS_ID, message.id()).readAt()).isEqualTo(NOW);
    }

    @Test
    void failsForAnUnknownMessage() {
        assertThatThrownBy(() -> inbox.markRead(BUSINESS_ID, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
        verify(messages, never()).save(any());
    }
}
