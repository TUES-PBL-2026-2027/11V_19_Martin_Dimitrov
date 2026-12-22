package com.notiflow.notifications.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface NotificationJpaRepository extends JpaRepository<NotificationEntity, UUID> {

    Optional<NotificationEntity> findByRequestBusinessIdAndId(UUID businessId, UUID id);

    List<NotificationEntity> findByRequestId(UUID requestId);
}
