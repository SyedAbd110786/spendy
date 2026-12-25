package com.spendy.security;

import com.spendy.common.api.ApiError;
import com.spendy.common.api.ErrorCode;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Fixed-window limiter: 5 attempts / 15 min per IP and per account (Blueprint 15.3). */
@Component
public class RateLimiter {
    private final int maxAttempts;
    private final Duration window;
    private final Map<String, Window> hits = new ConcurrentHashMap<>();

    public RateLimiter(com.spendy.config.AppProperties props) {
        this.maxAttempts = props.getRateLimitAttempts();
        this.window = Duration.ofMinutes(props.getRateLimitWindowMinutes());
    }

    public void check(String... keys) {
        Instant now = Instant.now();
        for (String key : keys) {
            Duration win = window;
            Window w = hits.compute(key, (k, existing) ->
                existing == null || now.isAfter(existing.resetAt) ? new Window(now, win) : existing);
            if (w.count >= maxAttempts) {
                throw new ApiError(429, ErrorCode.RATE_LIMITED,
                    "Too many attempts. Please try again in a few minutes.");
            }
        }
    }

    public void record(String... keys) {
        for (String key : keys) {
            hits.computeIfPresent(key, (k, w) -> {
                w.count++;
                return w;
            });
        }
    }

    private static class Window {
        final Instant resetAt;
        int count = 0;
        Window(Instant now, Duration window) { this.resetAt = now.plus(window); }
    }
}
