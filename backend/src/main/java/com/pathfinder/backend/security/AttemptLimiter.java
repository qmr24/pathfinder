package com.pathfinder.backend.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory fixed-window limiter. Counts are per application instance. */
@Component
public class AttemptLimiter {
    private static final int PURGE_THRESHOLD = 10_000;

    private record Window(int count, Instant endsAt) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    /** Counts one attempt and returns false once more than {@code max} fall in the window. */
    public boolean tryAcquire(String key, int max, Duration length) {
        Instant now = Instant.now();
        if (windows.size() > PURGE_THRESHOLD) {
            windows.values().removeIf(window -> window.endsAt().isBefore(now));
        }
        Window updated = windows.compute(key, (ignored, current) ->
                current == null || current.endsAt().isBefore(now)
                        ? new Window(1, now.plus(length))
                        : new Window(Math.min(current.count() + 1, max + 1), current.endsAt()));
        return updated.count() <= max;
    }

    public void reset(String key) {
        windows.remove(key);
    }

    public void resetPrefix(String prefix) {
        windows.keySet().removeIf(key -> key.startsWith(prefix));
    }
}
