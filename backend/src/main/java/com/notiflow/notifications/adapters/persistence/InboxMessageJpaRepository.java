package com.notiflow.notifications.adapters.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface InboxMessageJpaRepository extends JpaRepository<InboxMessageEntity, UUID> {

    @Query("""
            select m from InboxMessageEntity m join fetch m.notification n join fetch n.request r
            where r.businessId = :businessId and m.id = :id
            """)
    Optional<InboxMessageEntity> find(UUID businessId, UUID id);

    @Query("""
            select m from InboxMessageEntity m join fetch m.notification n join fetch n.request r
            where r.businessId = :businessId and m.recipient = :recipient
            order by m.createdAt desc, m.id
            """)
    List<InboxMessageEntity> findByRecipient(UUID businessId, String recipient, Pageable page);
}
