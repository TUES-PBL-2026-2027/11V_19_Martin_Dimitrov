package com.notiflow.delivery.adapters.persistence;

import com.notiflow.delivery.application.port.DeliveryJobRepository;
import com.notiflow.delivery.domain.DeliveryJob;
import org.springframework.stereotype.Repository;

@Repository
class JpaDeliveryJobRepository implements DeliveryJobRepository {

    private final DeliveryJobJpaRepository jobs;

    JpaDeliveryJobRepository(DeliveryJobJpaRepository jobs) {
        this.jobs = jobs;
    }

    @Override
    public void save(DeliveryJob job) {
        jobs.save(new DeliveryJobEntity(job));
    }
}
