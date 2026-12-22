package com.notiflow.notifications.domain;

import com.notiflow.shared.Channel;

import java.time.Instant;
import java.util.UUID;

public record Notification(UUID id, UUID requestId, UUID businessId, UUID templateId, Target target, Message message,
                           NotificationStatus status, Instant createdAt, Instant updatedAt) {

    public static Notification create(NotificationRequest request, UUID templateId, Target target, Message message) {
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

    private Notification moveTo(NotificationStatus next, Instant now) {
        if (!status.canBecome(next)) {
            throw new IllegalStateException("A %s notification cannot become %s".formatted(status, next));
        }
        return new Notification(id, requestId, businessId, templateId, target, message, next, createdAt, now);
    }
}
