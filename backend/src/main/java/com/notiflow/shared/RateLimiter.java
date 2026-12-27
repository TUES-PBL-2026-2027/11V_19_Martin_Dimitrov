package com.notiflow.shared;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;

import java.time.Duration;

/** Counts in memory, separately for each key. */
public class RateLimiter {

    private static final int MAX_KEYS = 100_000;

    private final Cache<Object, Bucket> buckets;
    private final long capacity;
    private final Duration period;

    public RateLimiter(long capacity, Duration period) {
        this.capacity = capacity;
        this.period = period;
        // An unused bucket is full again after one period, so it can be forgotten.
        this.buckets = Caffeine.newBuilder().expireAfterAccess(period).maximumSize(MAX_KEYS).build();
    }

    public void check(Object key) {
        var probe = buckets.get(key, newKey -> newBucket()).tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            throw new RateLimitExceededException(Duration.ofNanos(probe.getNanosToWaitForRefill()));
        }
    }

    /** Undoes one check. */
    public void giveBack(Object key) {
        Bucket bucket = buckets.getIfPresent(key);
        if (bucket != null) {
            bucket.addTokens(1);
        }
    }

    public void reset(Object key) {
        buckets.invalidate(key);
    }

    private Bucket newBucket() {
        return Bucket.builder()
                .addLimit(limit -> limit.capacity(capacity).refillGreedy(capacity, period))
                .build();
    }
}
