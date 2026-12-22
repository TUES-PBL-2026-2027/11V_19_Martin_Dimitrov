package com.notiflow.notifications.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface InboxMessageJpaRepository extends JpaRepository<InboxMessageEntity, UUID> {
}
