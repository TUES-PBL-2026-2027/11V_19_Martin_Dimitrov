package com.notiflow.delivery.adapters.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

interface DeliveryJobJpaRepository extends JpaRepository<DeliveryJobEntity, UUID> {

    @NativeQuery("""
            SELECT * FROM delivery_jobs
            WHERE completed_at IS NULL AND lease_token IS NULL AND next_attempt_at <= :now
            ORDER BY next_attempt_at LIMIT 1
            FOR UPDATE SKIP LOCKED
            """)
    Optional<DeliveryJobEntity> lockNextDue(Instant now);

    @NativeQuery("""
            SELECT * FROM delivery_jobs
            WHERE lease_token IS NOT NULL AND lease_until < :now
            ORDER BY lease_until LIMIT 1
            FOR UPDATE SKIP LOCKED
            """)
    Optional<DeliveryJobEntity> lockNextExpired(Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from DeliveryJobEntity j where j.id = :id")
    DeliveryJobEntity lock(UUID id);
}
