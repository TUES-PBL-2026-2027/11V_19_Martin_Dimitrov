package com.notiflow.timeline.application;

import com.notiflow.delivery.application.DeliveryHistory;
import com.notiflow.notifications.application.NotificationHistory;
import com.notiflow.shared.InvalidRequestException;
import com.notiflow.shared.NotFoundException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TimelineTest {

    static final Instant NOW = Instant.parse("2026-01-31T10:00:00Z");

    final NotificationHistory notifications = mock();
    final DeliveryHistory deliveries = mock();
    final Timeline timeline = new Timeline(notifications, deliveries, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void checksTheOwnerBeforeReadingAttempts() {
        UUID businessId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();
        when(notifications.get(businessId, notificationId)).thenThrow(new NotFoundException("Notification not found"));

        assertThatThrownBy(() -> timeline.details(businessId, notificationId)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(deliveries);
    }

    @Test
    void countsTheLast30DaysByDefault() {
        UUID businessId = UUID.randomUUID();

        timeline.statistics(businessId, null, null);

        verify(notifications).count(businessId, Instant.parse("2026-01-01T10:00:00Z"), NOW);
    }

    @Test
    void thePeriodMustHaveAPositiveLength() {
        assertThatThrownBy(() -> timeline.statistics(UUID.randomUUID(), NOW, NOW))
                .isInstanceOf(InvalidRequestException.class);
    }
}
