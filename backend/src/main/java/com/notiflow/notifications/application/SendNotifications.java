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
import com.notiflow.notifications.domain.Target;
import com.notiflow.notifications.domain.event.NotificationQueued;
import com.notiflow.notifications.domain.event.NotificationStatusChanged;
import com.notiflow.shared.Channel;
import com.notiflow.shared.ConflictException;
import com.notiflow.shared.InvalidRequestException;
import com.notiflow.templates.application.TemplateRenderer;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class SendNotifications {

    private static final int MAX_KEY_LENGTH = 255;

    private final NotificationRequestRepository requests;
    private final NotificationRepository notifications;
    private final InboxRepository inbox;
    private final BusinessProfiles profiles;
    private final EnabledChannels enabledChannels;
    private final TemplateRenderer templates;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    SendNotifications(NotificationRequestRepository requests, NotificationRepository notifications,
                      InboxRepository inbox, BusinessProfiles profiles, EnabledChannels enabledChannels,
                      TemplateRenderer templates, ApplicationEventPublisher events, Clock clock) {
        this.requests = requests;
        this.notifications = notifications;
        this.inbox = inbox;
        this.profiles = profiles;
        this.enabledChannels = enabledChannels;
        this.templates = templates;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Accepted send(UUID businessId, String idempotencyKey, SendCommand command) {
        if (idempotencyKey.isBlank() || idempotencyKey.length() > MAX_KEY_LENGTH) {
            throw new InvalidRequestException("Idempotency-Key must have 1 to 255 characters");
        }
        NotificationRequest request = new NotificationRequest(
                UUID.randomUUID(), businessId, idempotencyKey, command.hash(), clock.instant());
        if (!requests.insertIfAbsent(request)) {
            return originalResult(request);
        }
        List<Notification> created = command.targets().stream().map(target -> create(request, target, command)).toList();
        created.forEach(notification -> events.publishEvent(NotificationStatusChanged.of(notification)));
        return Accepted.of(request.id(), created);
    }

    private Accepted originalResult(NotificationRequest repeated) {
        NotificationRequest original = requests.get(repeated.businessId(), repeated.idempotencyKey());
        if (!original.requestHash().equals(repeated.requestHash())) {
            throw new ConflictException("This Idempotency-Key was already used for a different request");
        }
        return Accepted.of(original.id(), notifications.findByRequest(original.id()));
    }

    private Notification create(NotificationRequest request, Target target, SendCommand command) {
        if (!enabledChannels.isEnabled(request.businessId(), target.channel())) {
            throw new InvalidRequestException(target.channel() + " is not enabled");
        }
        Notification notification = render(request, target, command);
        return target.channel() == Channel.IN_APP ? deliverToInbox(notification) : queue(notification);
    }

    private Notification render(NotificationRequest request, Target target, SendCommand command) {
        Channel channel = target.channel();
        UUID templateId = null;
        Message message = command.message();
        if (message == null) {
            var rendered = templates.render(request.businessId(), command.templateId(), channel, command.variables());
            templateId = rendered.templateId();
            message = new Message(rendered.subject(), rendered.body());
        } else if (!channel.hasSubject()) {
            message = new Message(null, message.body());
        }
        return Notification.create(request, templateId, target, decorate(request.businessId(), channel, message));
    }

    private Message decorate(UUID businessId, Channel channel, Message message) {
        if (channel == Channel.IN_APP) {
            return message;
        }
        BusinessProfiles.Profile profile = profiles.profile(businessId);
        return message.wrap(profile.messagePrefix(), profile.messageSuffix());
    }

    private Notification deliverToInbox(Notification notification) {
        Instant now = notification.createdAt();
        Notification sent = notification.startSending(now).markSent(now);
        notifications.save(sent);
        inbox.save(InboxMessage.of(sent));
        return sent;
    }

    private Notification queue(Notification notification) {
        notifications.save(notification);
        events.publishEvent(new NotificationQueued(notification.id(), notification.createdAt()));
        return notification;
    }

    /** Has no statuses, so a repeated request gets exactly the same result. */
    public record Accepted(UUID requestId, List<Item> notifications) {

        static Accepted of(UUID requestId, List<Notification> notifications) {
            return new Accepted(requestId, notifications.stream()
                    .map(notification -> new Item(notification.id(), notification.channel()))
                    .sorted(Comparator.comparing(Item::channel))
                    .toList());
        }

        public record Item(UUID id, Channel channel) {
        }
    }
}
