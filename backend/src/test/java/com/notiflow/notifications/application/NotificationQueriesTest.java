package com.notiflow.notifications.application;

import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.shared.NotFoundException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class NotificationQueriesTest {

    final NotificationRepository notifications = mock();
    final NotificationQueries queries = new NotificationQueries(notifications);

    @Test
    void failsForAnUnknownNotification() {
        assertThatThrownBy(() -> queries.get(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
    }
}
