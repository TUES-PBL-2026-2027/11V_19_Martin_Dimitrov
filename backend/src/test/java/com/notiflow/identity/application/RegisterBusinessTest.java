package com.notiflow.identity.application;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.ApiKey;
import com.notiflow.identity.domain.Business;
import com.notiflow.shared.ConflictException;
import com.notiflow.shared.ForbiddenException;
import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RegisterBusinessTest {

    static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    final BusinessRepository businesses = mock();
    final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    final RegisterBusiness registerBusiness =
            new RegisterBusiness(businesses, passwordEncoder, Clock.fixed(NOW, ZoneOffset.UTC), "invite");

    @Test
    void storesOnlyHashesAndReturnsTheRawKey() {
        RegisterBusiness.Registered registered = registerBusiness.register(command("invite", "a long password"));

        ArgumentCaptor<Business> saved = ArgumentCaptor.captor();
        verify(businesses).save(saved.capture());
        Business business = saved.getValue();
        assertThat(business.id()).isEqualTo(registered.businessId());
        assertThat(business.createdAt()).isEqualTo(NOW);
        assertThat(passwordEncoder.matches("a long password", business.passwordHash())).isTrue();
        assertThat(business.apiKeyHash()).isEqualTo(new ApiKey(registered.apiKey()).hash());
    }

    @Test
    void rejectsAWrongInviteCode() {
        assertThatThrownBy(() -> registerBusiness.register(command("wrong", "a long password")))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(businesses);
    }

    @Test
    void rejectsAPasswordLongerThanBcryptSupports() {
        assertThatThrownBy(() -> registerBusiness.register(command("invite", "я".repeat(37))))
                .isInstanceOf(InvalidRequestException.class);
        verifyNoInteractions(businesses);
    }

    @Test
    void failsWhenTheEmailIsTaken() {
        doThrow(new ConflictException("taken")).when(businesses).save(any());

        assertThatThrownBy(() -> registerBusiness.register(command("invite", "a long password")))
                .isInstanceOf(ConflictException.class);
    }

    private static RegisterBusiness.Command command(String inviteCode, String password) {
        return new RegisterBusiness.Command(inviteCode, "owner@acme.com", password, "Acme", "[Acme] ", " Bye");
    }
}
