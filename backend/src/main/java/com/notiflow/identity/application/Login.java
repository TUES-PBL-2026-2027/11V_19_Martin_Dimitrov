package com.notiflow.identity.application;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.Business;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class Login {

    private final BusinessRepository businesses;
    private final PasswordEncoder passwordEncoder;
    private final String unknownBusinessHash;

    Login(BusinessRepository businesses, PasswordEncoder passwordEncoder) {
        this.businesses = businesses;
        this.passwordEncoder = passwordEncoder;
        this.unknownBusinessHash = passwordEncoder.encode("unknown");
    }

    // Always checks a hash, so the response time does not show which emails are registered.
    public Optional<UUID> login(String email, String password) {
        Optional<Business> business = businesses.findByLoginEmail(Business.normalizeEmail(email));
        String hash = business.map(Business::passwordHash).orElse(unknownBusinessHash);
        boolean matches = passwordEncoder.matches(password, hash);
        return business.filter(found -> matches).map(Business::id);
    }
}
