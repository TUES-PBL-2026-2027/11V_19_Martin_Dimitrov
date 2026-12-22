package com.notiflow.delivery.application.port;

import com.notiflow.delivery.domain.DeliveryJob;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** The lock methods hold the row until the end of the transaction. */
public interface DeliveryJobRepository {

    void save(DeliveryJob job);

    /** Skips jobs that other workers have locked. */
    Optional<DeliveryJob> lockNextDue(Instant now);

    /** Skips jobs that other workers have locked. */
    Optional<DeliveryJob> lockNextExpired(Instant now);

    DeliveryJob lock(UUID id);
}
