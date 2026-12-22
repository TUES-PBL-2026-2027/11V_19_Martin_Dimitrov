package com.notiflow.notifications.application;

import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.notifications.domain.Message;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.notifications.domain.Target;
import com.notiflow.notifications.domain.event.NotificationStatusChanged;
import com.notiflow.shared.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TrackDeliveryTest {

    final NotificationRepository notifications = mock();
    final ApplicationEventPublisher events = mock();
    final TrackDelivery delivery = new TrackDelivery(notifications, events, Clock.systemUTC());

    @Test
    void returnsTheMessageWhenSendingStarts() {
        Notification pending = notification(NotificationStatus.PENDING);

        var outbound = delivery.startSending(pending.id());

        assertThat(outbound.businessId()).isEqualTo(pending.businessId());
        assertThat(outbound.recipient()).isEqualTo("ana@example.com");
        assertThat(outbound.body()).isEqualTo("Hi");
        verifySaved(NotificationStatus.SENDING);
    }

    @Test
    void savesEveryOutcome() {
        delivery.markSent(notification(NotificationStatus.SENDING).id());
        verifySaved(NotificationStatus.SENT);
        delivery.markRetrying(notification(NotificationStatus.SENDING).id());
        verifySaved(NotificationStatus.RETRYING);
        delivery.markFailed(notification(NotificationStatus.SENDING).id());
        verifySaved(NotificationStatus.FAILED);
    }

    @Test
    void savesNothingAfterAForbiddenTransition() {
        UUID sent = notification(NotificationStatus.SENT).id();

        assertThatThrownBy(() -> delivery.startSending(sent)).isInstanceOf(IllegalStateException.class);
        verify(notifications, never()).save(any());
        verifyNoInteractions(events);
    }

    private Notification notification(NotificationStatus status) {
        Notification notification = new Notification(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                new Target(Channel.EMAIL, "ana@example.com"), new Message("Hello", "Hi"), status,
                Instant.EPOCH, Instant.EPOCH);
        when(notifications.get(notification.id())).thenReturn(notification);
        return notification;
    }

    private void verifySaved(NotificationStatus status) {
        verify(notifications).save(argThat(notification -> notification.status() == status));
        verify(events).publishEvent(
                argThat((NotificationStatusChanged event) -> event.status().equals(status.name())));
    }
}
