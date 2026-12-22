package com.notiflow.identity.application;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.ApiKey;
import com.notiflow.identity.domain.Business;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BusinessAccount implements BusinessProfiles {

    private final BusinessRepository businesses;

    BusinessAccount(BusinessRepository businesses) {
        this.businesses = businesses;
    }

    public Optional<UUID> authenticate(String apiKey) {
        return businesses.findByApiKeyHash(new ApiKey(apiKey).hash()).map(Business::id);
    }

    public Business get(UUID businessId) {
        return businesses.findById(businessId).orElseThrow();
    }

    @Override
    public Profile profile(UUID businessId) {
        Business business = get(businessId);
        return new Profile(business.messagePrefix(), business.messageSuffix(), business.allowedOrigins());
    }

    @Transactional
    public Business updateProfile(UUID businessId, String companyName, String messagePrefix, String messageSuffix,
                                  List<String> allowedOrigins) {
        Business business = get(businessId).withProfile(companyName, messagePrefix, messageSuffix, allowedOrigins);
        businesses.save(business);
        return business;
    }

    @Transactional
    public String rotateApiKey(UUID businessId) {
        ApiKey apiKey = ApiKey.generate();
        businesses.save(get(businessId).withApiKey(apiKey));
        return apiKey.value();
    }
}
