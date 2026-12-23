package com.ayushkumbhar.helpdesk.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ayushkumbhar.helpdesk.exception.TooManyRequestsException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginAttemptLimiterTest {

    private static final String KEY = "asha@example.com|10.0.0.1";
    private static final Instant T0 = Instant.parse("2026-01-01T09:00:00Z");

    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter();

    @Test
    void blocksAfterFiveFailuresUntilTheWindowEnds() {
        fail(4);
        assertThatCode(() -> limiter.check(KEY, T0)).doesNotThrowAnyException();
        fail(1);
        assertThatThrownBy(() -> limiter.check(KEY, T0)).isInstanceOf(TooManyRequestsException.class);

        Instant afterWindow = T0.plus(LoginAttemptLimiter.WINDOW).plusSeconds(1);
        assertThatCode(() -> limiter.check(KEY, afterWindow)).doesNotThrowAnyException();
    }

    @Test
    void aSuccessfulSignInClearsTheCount() {
        fail(4);
        limiter.clear(KEY);
        fail(4);
        assertThatCode(() -> limiter.check(KEY, T0)).doesNotThrowAnyException();
    }

    private void fail(int times) {
        for (int attempt = 0; attempt < times; attempt++) {
            limiter.recordFailure(KEY, T0);
        }
    }
}
