package com.notiflow.shared;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class RateLimiterTest {

    @Test
    void limitsEachKeySeparately() {
        RateLimiter limiter = new RateLimiter(2, Duration.ofMinutes(1));
        limiter.check("a");
        limiter.check("a");

        var e = catchThrowableOfType(RateLimitExceededException.class, () -> limiter.check("a"));

        assertThat(e.retryAfter()).isPositive().isLessThanOrEqualTo(Duration.ofSeconds(30));
        limiter.check("b");
    }
}
