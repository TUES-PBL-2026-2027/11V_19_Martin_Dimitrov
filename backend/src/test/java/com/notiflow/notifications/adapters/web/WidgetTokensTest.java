package com.notiflow.notifications.adapters.web;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WidgetTokensTest {

    static final Duration LIFETIME = Duration.ofMinutes(15);
    static final UUID BUSINESS_ID = UUID.randomUUID();

    final WidgetTokens tokens = new WidgetTokens(secret(32, 1), LIFETIME, Clock.systemUTC());

    @Test
    void readsItsOwnTokens() {
        Jwt token = tokens.decoder().decode(tokens.issue(BUSINESS_ID, "user-1").getTokenValue());

        assertThat(token.getSubject()).isEqualTo("user-1");
        assertThat(WidgetTokens.businessId(token)).isEqualTo(BUSINESS_ID);
        assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(LIFETIME);
    }

    @Test
    void rejectsExpiredAndForeignTokens() {
        Clock past = Clock.offset(Clock.system(ZoneOffset.UTC), Duration.ofHours(-1));
        String expired = new WidgetTokens(secret(32, 1), LIFETIME, past).issue(BUSINESS_ID, "user-1").getTokenValue();
        String foreign = new WidgetTokens(secret(32, 2), LIFETIME, Clock.systemUTC())
                .issue(BUSINESS_ID, "user-1").getTokenValue();

        assertThatThrownBy(() -> tokens.decoder().decode(expired)).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> tokens.decoder().decode(foreign)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsAShortSecret() {
        assertThatThrownBy(() -> new WidgetTokens(secret(16, 1), LIFETIME, Clock.systemUTC()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static String secret(int length, int value) {
        byte[] bytes = new byte[length];
        Arrays.fill(bytes, (byte) value);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
