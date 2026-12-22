package com.notiflow.delivery.adapters.persistence;

import com.notiflow.delivery.application.port.DeliveryAttemptRepository;
import com.notiflow.delivery.domain.DeliveryAttempt;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
class JpaDeliveryAttemptRepository implements DeliveryAttemptRepository {

    private final DeliveryAttemptJpaRepository attempts;

    JpaDeliveryAttemptRepository(DeliveryAttemptJpaRepository attempts) {
        this.attempts = attempts;
    }

    @Override
    public void save(DeliveryAttempt attempt) {
        attempts.save(new DeliveryAttemptEntity(attempt));
    }

    @Override
    public List<DeliveryAttempt> findByNotification(UUID notificationId) {
        return attempts.findByNotificationIdOrderByAttemptNumber(notificationId).stream()
                .map(DeliveryAttemptEntity::toDomain)
                .toList();
    }
}
