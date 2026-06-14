package com.fhirbridge.service;

import com.fhirbridge.config.RateLimitProperties;
import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class RateLimitService {

    private final RateLimitProperties rateLimitProperties;
    private final ConcurrentMap<Long, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitService(RateLimitProperties rateLimitProperties) {
        this.rateLimitProperties = rateLimitProperties;
    }

    public boolean tryConsume(Long userId) {
        if (!rateLimitProperties.isEnabled()) {
            return true;
        }

        return buckets.computeIfAbsent(userId, this::newBucket).tryConsume(1);
    }

    public long getRetryAfterSeconds() {
        return Math.max(1, rateLimitProperties.getRetryAfterSeconds());
    }

    public void clearBuckets() {
        buckets.clear();
    }

    private Bucket newBucket(Long userId) {
        long requestsPerMinute = Math.max(1, rateLimitProperties.getRequestsPerMinute());

        return Bucket.builder()
                .addLimit(limit -> limit
                        .capacity(requestsPerMinute)
                        .refillGreedy(requestsPerMinute, Duration.ofMinutes(1)))
                .build();
    }
}
