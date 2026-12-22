package com.notiflow.templates.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface TemplateJpaRepository extends JpaRepository<TemplateEntity, UUID> {

    Optional<TemplateEntity> findByBusinessIdAndId(UUID businessId, UUID id);

    Optional<TemplateEntity> findByBusinessIdAndIsDefaultTrue(UUID businessId);

    List<TemplateEntity> findByBusinessIdOrderByName(UUID businessId);

    boolean existsByBusinessIdAndNameAndIdNot(UUID businessId, String name, UUID id);

    @Modifying
    @Query("update TemplateEntity t set t.isDefault = false where t.businessId = ?1 and t.id <> ?2 and t.isDefault")
    void clearOtherDefaults(UUID businessId, UUID id);
}
