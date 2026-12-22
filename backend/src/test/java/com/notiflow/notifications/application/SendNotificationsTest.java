package com.notiflow.notifications.application;

import com.notiflow.identity.application.BusinessProfiles;
import com.notiflow.identity.application.EnabledChannels;
import com.notiflow.notifications.application.port.InboxRepository;
import com.notiflow.notifications.application.port.NotificationRepository;
import com.notiflow.notifications.application.port.NotificationRequestRepository;
import com.notiflow.notifications.domain.InboxMessage;
import com.notiflow.notifications.domain.Message;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.NotificationRequest;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.notifications.domain.Target;
import com.notiflow.notifications.domain.event.NotificationQueued;
import com.notiflow.notifications.domain.event.NotificationStatusChanged;
import com.notiflow.shared.Channel;
import com.notiflow.shared.ConflictException;
import com.notiflow.shared.InvalidRequestException;
import com.notiflow.templates.application.TemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SendNotificationsTest {

    static final UUID BUSINESS_ID = UUID.randomUUID();
    static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    static final Target INBOX = new Target(Channel.IN_APP, "user-1");
    static final Target EMAIL = new Target(Channel.EMAIL, "ana@example.com");
    static final Target DISCORD = new Target(Channel.DISCORD, null);
    static final Message MESSAGE = new Message("Hello", "Hi");

    final NotificationRequestRepository requests = mock();
    final NotificationRepository notifications = mock();
    final InboxRepository inbox = mock();
    final BusinessProfiles profiles = mock();
    final EnabledChannels enabledChannels = mock();
    final TemplateRenderer templates = mock();
    final ApplicationEventPublisher events = mock();
    final SendNotifications sendNotifications = new SendNotifications(requests, notifications, inbox, profiles,
            enabledChannels, templates, events, Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void acceptEverything() {
        when(requests.insertIfAbsent(any())).thenReturn(true);
        when(enabledChannels.isEnabled(eq(BUSINESS_ID), any())).thenReturn(true);
        when(profiles.profile(BUSINESS_ID)).thenReturn(new BusinessProfiles.Profile("[Acme] ", " Bye", List.of()));
    }

    @Test
    void createsOneNotificationPerChannelAndDecoratesOnlyExternalOnes() {
        var accepted = sendNotifications.send(BUSINESS_ID, "key", message(INBOX, DISCORD, EMAIL));

        assertThat(accepted.notifications()).extracting(SendNotifications.Accepted.Item::channel)
                .containsExactly(Channel.EMAIL, Channel.DISCORD, Channel.IN_APP);
        assertThat(saved(3)).extracting(Notification::channel, Notification::message, Notification::status)
                .containsExactly(
                        tuple(Channel.IN_APP, MESSAGE, NotificationStatus.SENT),
                        tuple(Channel.DISCORD, new Message(null, "[Acme] Hi Bye"), NotificationStatus.PENDING),
                        tuple(Channel.EMAIL, new Message("Hello", "[Acme] Hi Bye"), NotificationStatus.PENDING));
    }

    @Test
    void savesOnlyInAppMessagesToTheInbox() {
        sendNotifications.send(BUSINESS_ID, "key", message(INBOX, EMAIL));

        ArgumentCaptor<InboxMessage> saved = ArgumentCaptor.captor();
        verify(inbox).save(saved.capture());
        assertThat(saved.getValue().recipient()).isEqualTo("user-1");
        assertThat(saved.getValue().readAt()).isNull();
    }

    @Test
    void queuesOnlyExternalNotifications() {
        sendNotifications.send(BUSINESS_ID, "key", message(INBOX, EMAIL));

        Notification email = saved(2).get(1);
        verify(events).publishEvent(new NotificationQueued(email.id(), NOW));
        verify(events, times(1)).publishEvent(any(NotificationQueued.class));
    }

    @Test
    void publishesTheFirstStatusOfEveryNotification() {
        sendNotifications.send(BUSINESS_ID, "key", message(INBOX, EMAIL));

        for (Notification notification : saved(2)) {
            verify(events).publishEvent(NotificationStatusChanged.of(notification));
        }
    }

    @Test
    void rendersTheTemplateWhenThereIsNoMessage() {
        UUID templateId = UUID.randomUUID();
        when(templates.render(BUSINESS_ID, null, Channel.EMAIL, Map.of("a", "b")))
                .thenReturn(new TemplateRenderer.RenderedTemplate(templateId, "Subject", "Body"));

        sendNotifications.send(BUSINESS_ID, "key", new SendCommand(List.of(EMAIL), null, null, Map.of("a", "b")));

        Notification notification = saved(1).getFirst();
        assertThat(notification.templateId()).isEqualTo(templateId);
        assertThat(notification.message()).isEqualTo(new Message("Subject", "[Acme] Body Bye"));
    }

    @Test
    void rejectsADisabledChannel() {
        when(enabledChannels.isEnabled(BUSINESS_ID, Channel.DISCORD)).thenReturn(false);

        assertThatThrownBy(() -> sendNotifications.send(BUSINESS_ID, "key", message(DISCORD)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("DISCORD is not enabled");
    }

    @Test
    void repeatedRequestReturnsTheOriginalResult() {
        NotificationRequest original = original(message(INBOX).hash());
        Notification notification = Notification.create(original, null, INBOX, MESSAGE);
        when(notifications.findByRequest(original.id())).thenReturn(List.of(notification));

        var accepted = sendNotifications.send(BUSINESS_ID, "key", message(INBOX));

        assertThat(accepted.requestId()).isEqualTo(original.id());
        assertThat(accepted.notifications().getFirst().id()).isEqualTo(notification.id());
        verify(notifications, never()).save(any());
    }

    @Test
    void sameKeyWithAnotherBodyIsAConflict() {
        original("another hash");

        assertThatThrownBy(() -> sendNotifications.send(BUSINESS_ID, "key", message(INBOX)))
                .isInstanceOf(ConflictException.class);
        verify(notifications, never()).save(any());
    }

    @Test
    void rejectsAnInvalidKey() {
        for (String key : List.of("", " ", "a".repeat(256))) {
            assertThatThrownBy(() -> sendNotifications.send(BUSINESS_ID, key, message(INBOX)))
                    .isInstanceOf(InvalidRequestException.class);
        }
        verifyNoInteractions(requests);
    }

    private NotificationRequest original(String hash) {
        NotificationRequest original = new NotificationRequest(UUID.randomUUID(), BUSINESS_ID, "key", hash, NOW);
        when(requests.insertIfAbsent(any())).thenReturn(false);
        when(requests.get(BUSINESS_ID, "key")).thenReturn(original);
        return original;
    }

    private List<Notification> saved(int count) {
        ArgumentCaptor<Notification> saved = ArgumentCaptor.captor();
        verify(notifications, times(count)).save(saved.capture());
        return saved.getAllValues();
    }

    private static SendCommand message(Target... targets) {
        return new SendCommand(List.of(targets), MESSAGE, null, Map.of());
    }
}
