package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.BusinessAccount;
import com.notiflow.identity.application.Login;
import com.notiflow.shared.web.SecurityErrors;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
class SecurityConfig {

    static final String EMAIL_PARAMETER = "email";
    static final String SESSION_PATH = "/api/v1/session";

    private static final RequestMatcher REGISTRATION =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/businesses");
    private static final RequestMatcher LOGIN =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, SESSION_PATH);
    private static final RequestMatcher LOGOUT =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.DELETE, SESSION_PATH);

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Clients use an API key. The dashboard uses a session cookie and must send a CSRF token. */
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, BusinessAccount account, Login login, LoginLimits loginLimits,
                                    SecurityErrors errors) {
        return http
                .csrf(csrf -> csrf.spa().ignoringRequestMatchers(REGISTRATION, SecurityConfig::hasApiKey))
                .requestCache(AbstractHttpConfigurer::disable)
                .authenticationProvider(new LoginAuthenticationProvider(login))
                .formLogin(form -> form
                        .loginProcessingUrl(SESSION_PATH)
                        .usernameParameter(EMAIL_PARAMETER)
                        .successHandler((request, response, authentication) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler(errors::commence))
                .logout(logout -> logout
                        .logoutRequestMatcher(LOGOUT)
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.ASYNC).permitAll()
                        .requestMatchers(REGISTRATION).permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui.html", "/swagger-ui/**")
                        .permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(new LoginRateLimitFilter(LOGIN, loginLimits, errors),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new ApiKeyFilter(account), AuthorizationFilter.class)
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .build();
    }

    // Browsers cannot add this header to a forged request, and a wrong key is rejected even with a session.
    private static boolean hasApiKey(HttpServletRequest request) {
        return request.getHeader(ApiKeyFilter.HEADER) != null;
    }
}
