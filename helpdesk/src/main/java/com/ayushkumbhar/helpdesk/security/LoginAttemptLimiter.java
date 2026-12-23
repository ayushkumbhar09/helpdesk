package com.ayushkumbhar.helpdesk.security;

import com.ayushkumbhar.helpdesk.exception.TooManyRequestsException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Slows down password guessing. The key joins the email and the caller's address,
 * so a stranger's wrong guesses do not lock the real owner out.
 * Counts live in memory, so each running instance keeps its own.
 */
@Component
public class LoginAttemptLimiter {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_KEYS = 10_000;

    private final Map<String, Failures> failuresByKey = new ConcurrentHashMap<>();

    public void check(String key, Instant now) {
        Failures failures = failuresByKey.get(key);
        if (failures != null && !failures.isOld(now) && failures.count() >= MAX_FAILURES) {
            throw new TooManyRequestsException("Too many failed sign-ins. Wait 15 minutes and try again.");
        }
    }

    public void recordFailure(String key, Instant now) {
        if (failuresByKey.size() >= MAX_KEYS) {
            failuresByKey.values().removeIf(failures -> failures.isOld(now));
        }
        failuresByKey.compute(key, (ignored, failures) -> failures == null || failures.isOld(now)
                ? new Failures(1, now) : new Failures(failures.count() + 1, failures.since()));
    }

    public void clear(String key) {
        failuresByKey.remove(key);
    }

    private record Failures(int count, Instant since) {

        boolean isOld(Instant now) {
            return since.plus(WINDOW).isBefore(now);
        }
    }
}
