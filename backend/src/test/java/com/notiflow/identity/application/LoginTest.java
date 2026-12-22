package com.notiflow.identity.application;

import com.notiflow.identity.application.port.BusinessRepository;
import com.notiflow.identity.domain.ApiKey;
import com.notiflow.identity.domain.Business;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoginTest {

    final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    final BusinessRepository businesses = mock();
    final Login login = new Login(businesses, passwordEncoder);

    @Test
    void acceptsOnlyTheRightPasswordOfAKnownEmail() {
        Business business = Business.register("owner@acme.com", passwordEncoder.encode("a long password"), "Acme",
                "", "", ApiKey.generate(), Instant.EPOCH);
        when(businesses.findByLoginEmail("owner@acme.com")).thenReturn(Optional.of(business));

        assertThat(login.login("Owner@Acme.com", "a long password")).contains(business.id());
        assertThat(login.login("owner@acme.com", "wrong")).isEmpty();
        assertThat(login.login("other@acme.com", "unknown")).isEmpty();
    }
}
