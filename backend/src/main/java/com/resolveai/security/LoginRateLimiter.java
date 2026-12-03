package com.resolveai.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bounded sliding-window rate limiter for auth endpoints per client key (e.g. IP).
 * Periodically evicts expired entries to prevent unbounded memory growth.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS_PER_WINDOW = 10;
    private static final long WINDOW_MILLIS = 60_000L;
    private static final int PRUNE_THRESHOLD = 1_000;

    private final Map<String, Deque<Long>> attemptsByKey = new ConcurrentHashMap<>();

    public boolean tryAcquire(String clientKey) {
        return tryAcquire(clientKey, Instant.now().toEpochMilli());
    }

    boolean tryAcquire(String clientKey, long nowMillis) {
        if (attemptsByKey.size() > PRUNE_THRESHOLD) {
            pruneExpired(nowMillis);
        }

        final boolean[] allowed = {false};
        attemptsByKey.compute(clientKey, (key, existing) -> {
            Deque<Long> timestamps = existing != null ? existing : new ArrayDeque<>();
            evictExpired(timestamps, nowMillis);
            if (timestamps.size() < MAX_ATTEMPTS_PER_WINDOW) {
                timestamps.addLast(nowMillis);
                allowed[0] = true;
            }
            return timestamps.isEmpty() ? null : timestamps;
        });
        return allowed[0];
    }

    int trackedKeyCount() {
        return attemptsByKey.size();
    }

    private void pruneExpired(long nowMillis) {
        for (String key : attemptsByKey.keySet()) {
            attemptsByKey.computeIfPresent(key, (k, timestamps) -> {
                evictExpired(timestamps, nowMillis);
                return timestamps.isEmpty() ? null : timestamps;
            });
        }
    }

    private void evictExpired(Deque<Long> timestamps, long nowMillis) {
        long cutoff = nowMillis - WINDOW_MILLIS;
        while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
            timestamps.pollFirst();
        }
    }
}
