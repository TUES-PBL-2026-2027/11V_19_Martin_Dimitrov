package com.notiflow.identity.adapters.persistence;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.Business;
import com.notiflow.shared.ConflictException;
import org.springframework.dao.DataIntegrityViolationException;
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
        try {
            businesses.saveAndFlush(new BusinessEntity(business));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This email is already registered");
        }
    }

    @Override
    public Optional<Business> findById(UUID id) {
        return businesses.findById(id).map(BusinessEntity::toDomain);
    }

    @Override
    public Optional<Business> findByLoginEmail(String loginEmail) {
        return businesses.findByLoginEmail(loginEmail).map(BusinessEntity::toDomain);
    }

    @Override
    public Optional<Business> findByApiKeyHash(String apiKeyHash) {
        return businesses.findByApiKeyHash(apiKeyHash).map(BusinessEntity::toDomain);
    }
}
