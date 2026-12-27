package com.notiflow.identity.adapters.web;

import com.notiflow.identity.domain.Business;
import com.notiflow.shared.RateLimitExceededException;
import com.notiflow.shared.RateLimiter;
import com.notiflow.shared.web.SecurityErrors;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Every attempt counts at first, so parallel guesses cannot pass the limit. A successful login is not counted. */
class LoginRateLimitFilter extends OncePerRequestFilter {

    private final RequestMatcher login;
    private final RateLimiter perIp;
    private final RateLimiter perEmail;
    private final SecurityErrors errors;

    LoginRateLimitFilter(RequestMatcher login, LoginLimits limits, SecurityErrors errors) {
        this.login = login;
        this.perIp = new RateLimiter(limits.perIp(), limits.period());
        this.perEmail = new RateLimiter(limits.perEmail(), limits.period());
        this.errors = errors;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !login.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String ip = request.getRemoteAddr();
        String email = email(request);
        try {
            // The IP goes first, so a blocked client cannot use up the attempts of other people's emails.
            perIp.check(ip);
            perEmail.check(email);
        } catch (RateLimitExceededException e) {
            errors.tooManyRequests(request, response, e);
            return;
        }
        chain.doFilter(request, response);
        if (response.getStatus() == HttpStatus.NO_CONTENT.value()) {
            perIp.giveBack(ip);
            perEmail.reset(email);
        }
    }

    private static String email(HttpServletRequest request) {
        String email = request.getParameter(SecurityConfig.EMAIL_PARAMETER);
        return email == null ? "" : Business.normalizeEmail(email);
    }
}
