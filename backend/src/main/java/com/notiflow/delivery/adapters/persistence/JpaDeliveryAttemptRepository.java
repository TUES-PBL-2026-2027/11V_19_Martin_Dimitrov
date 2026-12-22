package com.notiflow.delivery.adapters.persistence;

import com.notiflow.delivery.application.port.DeliveryAttemptRepository;
import com.notiflow.delivery.domain.DeliveryAttempt;
import org.springframework.stereotype.Repository;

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
}
