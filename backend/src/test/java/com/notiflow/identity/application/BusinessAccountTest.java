package com.notiflow.identity.application;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.ApiKey;
import com.notiflow.identity.domain.Business;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BusinessAccountTest {

    final BusinessRepository businesses = mock();
    final BusinessAccount account = new BusinessAccount(businesses);
    final ApiKey apiKey = ApiKey.generate();
    final Business business =
            Business.register("owner@acme.com", "hash", "Acme", "[Acme] ", " Bye", apiKey, Instant.EPOCH);

    @Test
    void authenticatesByTheHashOfTheKey() {
        when(businesses.findByApiKeyHash(apiKey.hash())).thenReturn(Optional.of(business));

        assertThat(account.authenticate(apiKey.value())).contains(business.id());
        assertThat(account.authenticate("nf_other")).isEmpty();
    }

    @Test
    void updatesOnlyTheProfile() {
        when(businesses.findById(business.id())).thenReturn(Optional.of(business));

        Business updated = account.updateProfile(business.id(), "New", "<", ">", List.of("https://new.com"));

        assertThat(updated).isEqualTo(business.withProfile("New", "<", ">", List.of("https://new.com")));
        assertThat(updated.apiKeyHash()).isEqualTo(apiKey.hash());
        assertThat(updated.loginEmail()).isEqualTo(business.loginEmail());
        verify(businesses).save(updated);
    }

    @Test
    void rotationReplacesTheKey() {
        when(businesses.findById(business.id())).thenReturn(Optional.of(business));

        String newKey = account.rotateApiKey(business.id());

        assertThat(newKey).isNotEqualTo(apiKey.value());
        verify(businesses).save(business.withApiKey(new ApiKey(newKey)));
    }
}
