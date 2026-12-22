package com.notiflow.notifications.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InboxMessageTest {

    @Test
    void keepsTheFirstReadTime() {
        InboxMessage message = new InboxMessage(UUID.randomUUID(), UUID.randomUUID(), "user-1",
                new Message(null, "Hi"), null, Instant.EPOCH);
        Instant first = Instant.EPOCH.plusSeconds(1);

        InboxMessage read = message.markRead(first);

        assertThat(read.readAt()).isEqualTo(first);
        assertThat(read.markRead(first.plusSeconds(1)).readAt()).isEqualTo(first);
    }
}
