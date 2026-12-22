package com.notiflow.notifications.adapters.web;

import com.notiflow.identity.application.BusinessProfiles;
import com.notiflow.shared.web.SecurityErrors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

@Configuration
class WidgetSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain widgetSecurity(HttpSecurity http, WidgetTokens tokens, BusinessProfiles profiles,
                                       SecurityErrors errors) {
        CorsConfiguration cors = corsForAnyOrigin();
        return http
                .securityMatcher("/api/v1/widget/**")
                .csrf(AbstractHttpConfigurer::disable)
                .cors(configurer -> configurer.configurationSource(request -> cors))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests.anyRequest().access(fromAllowedOrigin(profiles)))
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.decoder(tokens.decoder()))
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .build();
    }

    // A preflight request has no token, so the business is unknown. The real request is checked below.
    private static CorsConfiguration corsForAnyOrigin() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(CorsConfiguration.ALL));
        cors.setAllowedMethods(List.of("GET", "POST"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION));
        return cors;
    }

    private static AuthorizationManager<RequestAuthorizationContext> fromAllowedOrigin(BusinessProfiles profiles) {
        return (authentication, context) -> {
            String origin = context.getRequest().getHeader(HttpHeaders.ORIGIN);
            return new AuthorizationDecision(origin != null
                    && authentication.get() instanceof JwtAuthenticationToken token
                    && profiles.profile(WidgetTokens.businessId(token.getToken())).allowedOrigins().contains(origin));
        };
    }
}
