package com.insider.referral.common;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * In-memory fixed-window rate limiter (spec 13) for OTP, login and request creation.
 * Fine for a single-instance MVP; swap for Redis when running several nodes.
 */
@Component
public class RateLimiter {
    private record Window(long startMillis, int count) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    public RateLimiter(Clock clock) { this.clock = clock; }

    public void check(String key, int max, Duration window) {
        long now = clock.millis();
        Window w = windows.compute(key, (k, old) ->
                old == null || now - old.startMillis() >= window.toMillis()
                        ? new Window(now, 1)
                        : new Window(old.startMillis(), old.count() + 1));
        if (w.count() > max) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many attempts, try again later");
        }
    }
}
