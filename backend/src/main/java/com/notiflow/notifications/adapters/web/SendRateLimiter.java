package com.notiflow.notifications.adapters.web;

import com.notiflow.shared.RateLimitExceededException;
import io.github.bucket4j.Bucket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
class SendRateLimiter {

    private final Map<UUID, Bucket> buckets = new ConcurrentHashMap<>();
    private final long requestsPerMinute;

    SendRateLimiter(@Value("${notiflow.send-requests-per-minute}") long requestsPerMinute) {
        this.requestsPerMinute = requestsPerMinute;
    }

    void check(UUID businessId) {
        var probe = buckets.computeIfAbsent(businessId, id -> newBucket()).tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            throw new RateLimitExceededException(Duration.ofNanos(probe.getNanosToWaitForRefill()));
        }
    }

    private Bucket newBucket() {
        return Bucket.builder()
                .addLimit(limit -> limit.capacity(requestsPerMinute)
                        .refillGreedy(requestsPerMinute, Duration.ofMinutes(1)))
                .build();
    }
}
