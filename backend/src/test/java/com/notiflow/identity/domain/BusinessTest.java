package com.notiflow.identity.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessTest {

    @Test
    void registersWithANormalizedEmailAndOnlyTheKeyPrefixAndHash() {
        ApiKey key = ApiKey.generate();

        Business business = Business.register(" Owner@Acme.COM ", "hash", "Acme", "[Acme] ", "", key, Instant.EPOCH);

        assertThat(business.loginEmail()).isEqualTo("owner@acme.com");
        assertThat(business.apiKeyPrefix()).isEqualTo(key.prefix());
        assertThat(business.apiKeyHash()).isEqualTo(key.hash());
        assertThat(business.toString()).doesNotContain(key.value());
        assertThat(business.allowedOrigins()).isEmpty();
    }
}
