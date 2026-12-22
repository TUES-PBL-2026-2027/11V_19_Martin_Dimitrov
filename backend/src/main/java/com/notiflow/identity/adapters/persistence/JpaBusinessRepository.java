package com.notiflow.identity.adapters.persistence;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.Business;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class JpaBusinessRepository implements BusinessRepository {

    private final BusinessJpaRepository businesses;

    JpaBusinessRepository(BusinessJpaRepository businesses) {
        this.businesses = businesses;
    }

    @Override
    public void save(Business business) {
        businesses.save(new BusinessEntity(business));
    }

    @Override
    public Optional<Business> findById(UUID id) {
        return businesses.findById(id).map(BusinessEntity::toDomain);
    }

    @Override
    public Optional<Business> findByApiKeyHash(String apiKeyHash) {
        return businesses.findByApiKeyHash(apiKeyHash).map(BusinessEntity::toDomain);
    }

    @Override
    public boolean existsByLoginEmail(String loginEmail) {
        return businesses.existsByLoginEmail(loginEmail);
    }
}
