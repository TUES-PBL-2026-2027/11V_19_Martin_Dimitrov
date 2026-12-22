package com.notiflow.identity.application.port;

import com.notiflow.identity.domain.Business;

import java.util.Optional;
import java.util.UUID;

public interface BusinessRepository {

    void save(Business business);

    Optional<Business> findById(UUID id);

    Optional<Business> findByLoginEmail(String loginEmail);

    Optional<Business> findByApiKeyHash(String apiKeyHash);
}
