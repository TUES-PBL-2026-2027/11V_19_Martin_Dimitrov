package com.notiflow.notifications.adapters.web;

import com.notiflow.shared.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class SendRateLimiterTest {

    @Test
    void limitsEachBusinessSeparately() {
        SendRateLimiter limiter = new SendRateLimiter(2);
        UUID businessId = UUID.randomUUID();
        limiter.check(businessId);
        limiter.check(businessId);

        var e = catchThrowableOfType(RateLimitExceededException.class, () -> limiter.check(businessId));

        assertThat(e.retryAfter()).isPositive().isLessThanOrEqualTo(Duration.ofSeconds(30));
        limiter.check(UUID.randomUUID());
    }
}
