package com.notiflow.notifications.application;

import com.notiflow.shared.Channel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Read access to the notifications of a business for other modules. */
public interface NotificationHistory {

    /** Newest first. A null channel or status matches everything. */
    List<Entry> list(UUID businessId, Channel channel, String status, int page, int size);

    Entry get(UUID businessId, UUID notificationId);

    /** Counts notifications created from the first moment until before the second. */
    List<StatusCount> count(UUID businessId, Instant from, Instant to);

    record StatusCount(Channel channel, String status, long count) {
    }

    record Entry(UUID id, UUID requestId, UUID templateId, Channel channel, String recipient, String subject,
                 String body, String status, Instant createdAt, Instant updatedAt) {
    }
}
