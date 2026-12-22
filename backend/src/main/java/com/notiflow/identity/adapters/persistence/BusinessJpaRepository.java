package com.notiflow.identity.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface BusinessJpaRepository extends JpaRepository<BusinessEntity, UUID> {

    Optional<BusinessEntity> findByLoginEmail(String loginEmail);

    Optional<BusinessEntity> findByApiKeyHash(String apiKeyHash);
}
