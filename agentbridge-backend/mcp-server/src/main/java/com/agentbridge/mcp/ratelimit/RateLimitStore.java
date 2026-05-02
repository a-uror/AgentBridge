package com.agentbridge.mcp.ratelimit;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class RateLimitStore {

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private static final int REQUESTS_PER_MINUTE = 100;

    public Bucket getBucket(String callerKey) {
        return buckets.computeIfAbsent(callerKey, key ->
            Bucket.builder()
                .addLimit(limit -> limit.capacity(REQUESTS_PER_MINUTE)
                    .refillGreedy(REQUESTS_PER_MINUTE, Duration.ofMinutes(1)))
                .build()
        );
    }
}

// Made with Bob
