package com.notiflow.notifications.adapters.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/** Signed tokens that open the inbox of one recipient. The recipient is the subject of the token. */
@Component
class WidgetTokens {

    private static final int MIN_SECRET_BYTES = 32;
    private static final String BUSINESS_CLAIM = "business";

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration lifetime;
    private final Clock clock;

    WidgetTokens(@Value("${notiflow.widget-token.secret}") String base64Secret,
                 @Value("${notiflow.widget-token.lifetime}") Duration lifetime, Clock clock) {
        byte[] secret = Base64.getDecoder().decode(base64Secret);
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("notiflow.widget-token.secret must be at least 32 bytes in Base64");
        }
        SecretKey key = new SecretKeySpec(secret, "HmacSHA256");
        this.encoder = NimbusJwtEncoder.withSecretKey(key).build();
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        this.lifetime = lifetime;
        this.clock = clock;
    }

    Jwt issue(UUID businessId, String recipient) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(recipient)
                .claim(BUSINESS_CLAIM, businessId.toString())
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
    }

    JwtDecoder decoder() {
        return decoder;
    }

    static UUID businessId(Jwt token) {
        return UUID.fromString(token.getClaimAsString(BUSINESS_CLAIM));
    }
}
