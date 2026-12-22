package com.notiflow.delivery.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetryPolicyTest {

    @Test
    void givesOneDelayAfterEachAttemptExceptTheLast() {
        RetryPolicy policy = new RetryPolicy(List.of(Duration.ofSeconds(1), Duration.ofSeconds(5)));

        assertThat(policy.delayAfter(1)).contains(Duration.ofSeconds(1));
        assertThat(policy.delayAfter(2)).contains(Duration.ofSeconds(5));
        assertThat(policy.delayAfter(3)).isEmpty();
    }

    @Test
    void delaysMustGrow() {
        assertThatThrownBy(() -> new RetryPolicy(List.of(Duration.ofSeconds(5), Duration.ofSeconds(5))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetryPolicy(List.of(Duration.ZERO))).isInstanceOf(IllegalArgumentException.class);
    }
}
