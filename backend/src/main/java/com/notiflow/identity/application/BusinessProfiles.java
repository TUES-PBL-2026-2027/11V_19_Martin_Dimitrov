package com.notiflow.identity.application;

import java.util.List;
import java.util.UUID;

public interface BusinessProfiles {

    Profile profile(UUID businessId);

    record Profile(String messagePrefix, String messageSuffix, List<String> allowedOrigins) {
    }
}
