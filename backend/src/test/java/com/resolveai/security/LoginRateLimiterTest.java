package com.resolveai.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimiterTest {

    @Test
    void allowsUpToTenAttemptsThenBlocksUntilWindowExpires() {
        LoginRateLimiter limiter = new LoginRateLimiter();
        long start = 1_000_000L;

        for (int i = 0; i < 10; i++) {
            assertThat(limiter.tryAcquire("127.0.0.1", start + i)).isTrue();
        }
        assertThat(limiter.tryAcquire("127.0.0.1", start + 500)).isFalse();
        assertThat(limiter.tryAcquire("10.0.0.2", start + 500)).isTrue();
        assertThat(limiter.tryAcquire("127.0.0.1", start + 60_001L)).isTrue();
    }

    @Test
    void prunesExpiredKeysWhenThresholdExceeded() {
        LoginRateLimiter limiter = new LoginRateLimiter();
        long start = 1_000_000L;

        for (int i = 0; i < 1_005; i++) {
            assertThat(limiter.tryAcquire("192.168.1." + i, start)).isTrue();
        }
        assertThat(limiter.tryAcquire("10.10.10.10", start + 60_001L)).isTrue();
        assertThat(limiter.trackedKeyCount()).isEqualTo(1);
    }
}
