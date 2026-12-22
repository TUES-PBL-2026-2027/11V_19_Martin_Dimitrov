package com.notiflow.identity.domain;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public record Business(
        UUID id,
        String loginEmail,
        String passwordHash,
        String companyName,
        String messagePrefix,
        String messageSuffix,
        String apiKeyPrefix,
        String apiKeyHash,
        List<String> allowedOrigins,
        Instant createdAt) {

    public static Business register(String loginEmail, String passwordHash, String companyName,
                                    String messagePrefix, String messageSuffix, ApiKey apiKey, Instant now) {
        return new Business(UUID.randomUUID(), normalizeEmail(loginEmail), passwordHash, companyName,
                messagePrefix, messageSuffix, apiKey.prefix(), apiKey.hash(), List.of(), now);
    }

    public Business withApiKey(ApiKey apiKey) {
        return new Business(id, loginEmail, passwordHash, companyName, messagePrefix, messageSuffix,
                apiKey.prefix(), apiKey.hash(), allowedOrigins, createdAt);
    }

    public Business withProfile(String companyName, String messagePrefix, String messageSuffix,
                                List<String> allowedOrigins) {
        return new Business(id, loginEmail, passwordHash, companyName, messagePrefix, messageSuffix,
                apiKeyPrefix, apiKeyHash, List.copyOf(allowedOrigins), createdAt);
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
