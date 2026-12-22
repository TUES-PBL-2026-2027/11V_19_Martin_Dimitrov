package com.notiflow.delivery.domain;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/** One attempt, then one more after each delay. */
public record RetryPolicy(List<Duration> delays) {

    public RetryPolicy {
        Duration previous = Duration.ZERO;
        for (Duration delay : delays) {
            if (delay.compareTo(previous) <= 0) {
                throw new IllegalArgumentException("Retry delays must be positive and growing");
            }
            previous = delay;
        }
    }

    public Optional<Duration> delayAfter(int attemptCount) {
        return attemptCount <= delays.size() ? Optional.of(delays.get(attemptCount - 1)) : Optional.empty();
    }
}
