package com.notiflow.identity.adapters;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.ApiKey;
import com.notiflow.identity.domain.Business;
import com.notiflow.shared.ConflictException;
import com.notiflow.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
class BusinessRepositoryIntegrationTest {

    @Autowired
    BusinessRepository businesses;

    @Test
    void savesAndFindsABusiness() {
        Business business = business(UUID.randomUUID() + "@acme.com");

        businesses.save(business);

        assertThat(businesses.findById(business.id())).contains(business);
        assertThat(businesses.findByApiKeyHash(business.apiKeyHash())).contains(business);
    }

    @Test
    void rejectsADuplicateEmail() {
        String email = UUID.randomUUID() + "@acme.com";
        businesses.save(business(email));

        assertThatThrownBy(() -> businesses.save(business(email)))
                .isInstanceOf(ConflictException.class);
    }

    private static Business business(String email) {
        ApiKey key = ApiKey.generate();
        return new Business(UUID.randomUUID(), email, "hash", "Acme", "[Acme] ", " Bye", key.prefix(), key.hash(),
                List.of("https://acme.com"), Instant.parse("2026-01-01T10:00:00Z"));
    }
}
