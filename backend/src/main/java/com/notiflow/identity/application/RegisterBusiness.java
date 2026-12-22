package com.notiflow.identity.application;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.ApiKey;
import com.notiflow.identity.domain.Business;
import com.notiflow.shared.ForbiddenException;
import com.notiflow.shared.InvalidRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.UUID;

@Service
public class RegisterBusiness {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final BusinessRepository businesses;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final byte[] inviteCode;

    RegisterBusiness(BusinessRepository businesses, PasswordEncoder passwordEncoder, Clock clock,
                     @Value("${notiflow.invite-code}") String inviteCode) {
        this.businesses = businesses;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.inviteCode = inviteCode.getBytes(StandardCharsets.UTF_8);
    }

    public Registered register(Command command) {
        if (!MessageDigest.isEqual(inviteCode, command.inviteCode().getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenException("Invalid invite code");
        }
        if (command.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new InvalidRequestException("Password must be at most 72 bytes");
        }
        ApiKey apiKey = ApiKey.generate();
        Business business = Business.register(command.loginEmail(), passwordEncoder.encode(command.password()),
                command.companyName(), command.messagePrefix(), command.messageSuffix(), apiKey, clock.instant());
        businesses.save(business);
        return new Registered(business.id(), apiKey.value());
    }

    public record Command(String inviteCode, String loginEmail, String password, String companyName,
                          String messagePrefix, String messageSuffix) {
    }

    public record Registered(UUID businessId, String apiKey) {
    }
}
