package kg.ecla.themis.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginGuardTest {
    private Instant now = Instant.parse("2026-12-24T18:00:00Z");
    private final LoginGuard guard = new LoginGuard(new Clock() {
        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    });

    @Test
    void locksForThirtySecondsAfterFiveFailures() {
        for (int i = 0; i < 4; i++) {
            guard.recordFailure();
        }
        assertFalse(guard.isLocked());
        assertEquals(1, guard.attemptsLeft());

        guard.recordFailure();
        assertTrue(guard.isLocked());
        assertEquals(30, guard.secondsLeft());

        now = now.plusSeconds(29);
        assertTrue(guard.isLocked());
        now = now.plusSeconds(1);
        assertFalse(guard.isLocked());
        assertEquals(5, guard.attemptsLeft());
    }

    @Test
    void successStartsTheCountAgain() {
        for (int i = 0; i < 4; i++) {
            guard.recordFailure();
        }
        guard.recordSuccess();
        guard.recordFailure();
        assertFalse(guard.isLocked());
        assertEquals(4, guard.attemptsLeft());
    }
}
