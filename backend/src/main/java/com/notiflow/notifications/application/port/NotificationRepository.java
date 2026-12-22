package com.notiflow.notifications.application.port;

import com.notiflow.notifications.application.NotificationHistory.StatusCount;
import com.notiflow.notifications.domain.Notification;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.shared.Channel;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    void save(Notification notification);

    Notification get(UUID id);

    Optional<Notification> find(UUID businessId, UUID id);

    List<Notification> findByRequest(UUID requestId);

    /** Newest first. A null channel or status matches everything. */
    List<Notification> search(UUID businessId, Channel channel, NotificationStatus status, int page, int size);

    List<StatusCount> count(UUID businessId, Instant from, Instant to);
}
