package com.notiflow.delivery.adapters.persistence;

import com.notiflow.delivery.application.port.DeliveryJobRepository;
import com.notiflow.delivery.domain.DeliveryJob;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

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

    @Override
    public Optional<DeliveryJob> lockNextDue(Instant now) {
        return jobs.lockNextDue(now).map(DeliveryJobEntity::toDomain);
    }

    @Override
    public Optional<DeliveryJob> lockNextExpired(Instant now) {
        return jobs.lockNextExpired(now).map(DeliveryJobEntity::toDomain);
    }

    @Override
    public DeliveryJob lock(UUID id) {
        return jobs.lock(id).toDomain();
    }
}
