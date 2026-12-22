package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.Login;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

class LoginAuthenticationProvider implements AuthenticationProvider {

    private final Login login;

    LoginAuthenticationProvider(Login login) {
        this.login = login;
    }

    @Override
    public Authentication authenticate(Authentication request) {
        UUID businessId = login.login(request.getName(), String.valueOf(request.getCredentials()))
                .orElseThrow(() -> new BadCredentialsException("Wrong email or password"));
        return UsernamePasswordAuthenticationToken.authenticated(businessId, null, List.of());
    }

    @Override
    public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
    }
}
