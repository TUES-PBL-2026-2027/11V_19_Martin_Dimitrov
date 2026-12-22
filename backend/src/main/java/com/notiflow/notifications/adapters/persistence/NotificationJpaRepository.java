package com.notiflow.notifications.adapters.persistence;

import com.notiflow.notifications.application.NotificationHistory.StatusCount;
import com.notiflow.notifications.domain.NotificationStatus;
import com.notiflow.shared.Channel;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface NotificationJpaRepository extends JpaRepository<NotificationEntity, UUID> {

    Optional<NotificationEntity> findByRequestBusinessIdAndId(UUID businessId, UUID id);

    List<NotificationEntity> findByRequestId(UUID requestId);

    @Query("""
            select n from NotificationEntity n join fetch n.request r
            where r.businessId = :businessId
              and (:channel is null or n.channel = :channel)
              and (:status is null or n.status = :status)
            order by r.createdAt desc, n.id
            """)
    List<NotificationEntity> search(UUID businessId, Channel channel, NotificationStatus status, Pageable page);

    @Query("""
            select n.channel, cast(n.status as string), count(n) from NotificationEntity n join n.request r
            where r.businessId = :businessId and r.createdAt >= :from and r.createdAt < :to
            group by n.channel, n.status
            order by n.channel, n.status
            """)
    List<StatusCount> count(UUID businessId, Instant from, Instant to);
}
