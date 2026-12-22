package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.application.port.NotificationRequestRepository;
import com.notiflow.notifications.domain.NotificationRequest;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
class JpaNotificationRequestRepository implements NotificationRequestRepository {

    private final NotificationRequestJpaRepository requests;

    JpaNotificationRequestRepository(NotificationRequestJpaRepository requests) {
        this.requests = requests;
    }

    @Override
    public boolean insertIfAbsent(NotificationRequest request) {
        return requests.insertIfAbsent(request) == 1;
    }

    @Override
    public NotificationRequest get(UUID businessId, String idempotencyKey) {
        return requests.findByBusinessIdAndIdempotencyKey(businessId, idempotencyKey).toDomain();
    }
}
