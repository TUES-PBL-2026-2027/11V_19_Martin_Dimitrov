package com.notiflow.notifications.adapters.web;

import com.notiflow.shared.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
class SendRateLimiter {

    private final RateLimiter limiter;

    SendRateLimiter(@Value("${notiflow.send-requests-per-minute}") long requestsPerMinute) {
        limiter = new RateLimiter(requestsPerMinute, Duration.ofMinutes(1));
    }

    void check(UUID businessId) {
        limiter.check(businessId);
    }
}
