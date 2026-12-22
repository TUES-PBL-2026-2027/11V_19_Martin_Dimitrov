package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.domain.NotificationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import java.util.UUID;

interface NotificationRequestJpaRepository extends JpaRepository<NotificationRequestEntity, UUID> {

    @Modifying
    @NativeQuery("""
            INSERT INTO notification_requests (id, business_id, idempotency_key, request_hash, created_at)
            VALUES (:#{#r.id}, :#{#r.businessId}, :#{#r.idempotencyKey}, :#{#r.requestHash}, :#{#r.createdAt})
            ON CONFLICT (business_id, idempotency_key) DO NOTHING
            """)
    int insertIfAbsent(NotificationRequest r);

    NotificationRequestEntity findByBusinessIdAndIdempotencyKey(UUID businessId, String idempotencyKey);
}
