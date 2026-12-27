package com.notiflow.notifications.domain;

import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record Notification(UUID id, UUID requestId, UUID businessId, UUID templateId, Target target, Message message,
                           NotificationStatus status, Instant createdAt, Instant updatedAt) {

    private static final Map<Channel, Integer> MAX_BODY_CHARACTERS = Map.of(Channel.TELEGRAM, 4096, Channel.DISCORD, 2000);

    public static Notification create(NotificationRequest request, UUID templateId, Target target, Message message) {
        checkLength(target.channel(), message.body());
        return new Notification(UUID.randomUUID(), request.id(), request.businessId(), templateId, target, message,
                NotificationStatus.PENDING, request.createdAt(), request.createdAt());
    }

    public Channel channel() {
        return target.channel();
    }

    public Notification startSending(Instant now) {
        return moveTo(NotificationStatus.SENDING, now);
    }

    public Notification markSent(Instant now) {
        return moveTo(NotificationStatus.SENT, now);
    }

    public Notification markRetrying(Instant now) {
        return moveTo(NotificationStatus.RETRYING, now);
    }

    public Notification markFailed(Instant now) {
        return moveTo(NotificationStatus.FAILED, now);
    }

    // Counts an emoji as one character, like Telegram and Discord do.
    private static void checkLength(Channel channel, String body) {
        Integer max = MAX_BODY_CHARACTERS.get(channel);
        if (max != null && body.codePointCount(0, body.length()) > max) {
            throw new InvalidRequestException(
                    "%s messages can have at most %d characters, with prefix and suffix".formatted(channel, max));
        }
    }

    private Notification moveTo(NotificationStatus next, Instant now) {
        if (!status.canBecome(next)) {
            throw new IllegalStateException("A %s notification cannot become %s".formatted(status, next));
        }
        return new Notification(id, requestId, businessId, templateId, target, message, next, createdAt, now);
    }
}
