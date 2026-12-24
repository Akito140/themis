package kg.ecla.themis.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Counts wrong passwords in a row and blocks login for 30 seconds after the fifth one. */
public class LoginGuard {
    public static final int MAX_ATTEMPTS = 5;
    public static final Duration LOCK_TIME = Duration.ofSeconds(30);

    private final Clock clock; // tests pass their own clock instead of waiting 30 seconds
    private int failures;
    private Instant lockedUntil = Instant.MIN;

    public LoginGuard() {
        this(Clock.systemUTC());
    }

    LoginGuard(Clock clock) {
        this.clock = clock;
    }

    public void recordFailure() {
        failures++;
        if (failures >= MAX_ATTEMPTS) {
            lockedUntil = clock.instant().plus(LOCK_TIME);
            failures = 0; // after the pause the user gets five new attempts
        }
    }

    public void recordSuccess() {
        failures = 0;
    }

    public boolean isLocked() {
        return clock.instant().isBefore(lockedUntil);
    }

    /** Seconds until login is possible again, rounded up. */
    public long secondsLeft() {
        if (!isLocked()) {
            return 0;
        }
        return (Duration.between(clock.instant(), lockedUntil).toMillis() + 999) / 1000;
    }

    public int attemptsLeft() {
        return isLocked() ? 0 : MAX_ATTEMPTS - failures;
    }
}
