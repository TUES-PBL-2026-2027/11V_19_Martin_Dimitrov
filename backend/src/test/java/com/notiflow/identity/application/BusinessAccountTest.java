package com.notiflow.identity.application;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.ApiKey;
import com.notiflow.identity.domain.Business;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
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
}
