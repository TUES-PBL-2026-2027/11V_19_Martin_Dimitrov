package com.notiflow.timeline.application;

import com.notiflow.delivery.application.DeliveryHistory;
import com.notiflow.notifications.application.NotificationHistory;
import com.notiflow.shared.NotFoundException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TimelineTest {

    final NotificationHistory notifications = mock();
    final DeliveryHistory deliveries = mock();
    final Timeline timeline = new Timeline(notifications, deliveries);

    @Test
    void checksTheOwnerBeforeReadingAttempts() {
        UUID businessId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();
        when(notifications.get(businessId, notificationId)).thenThrow(new NotFoundException("Notification not found"));

        assertThatThrownBy(() -> timeline.details(businessId, notificationId)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(deliveries);
    }
}
