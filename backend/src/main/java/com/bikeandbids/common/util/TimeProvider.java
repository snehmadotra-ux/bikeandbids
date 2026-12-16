package com.bikeandbids.common.util;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Injectable UTC clock abstraction so auction countdowns and soft-close logic are deterministically testable.
 */
@Component
public class TimeProvider {

    private final Clock clock;

    public TimeProvider() {
        this.clock = Clock.systemUTC();
    }

    public TimeProvider(Clock clock) {
        this.clock = clock;
    }

    public Instant now() {
        return clock.instant();
    }

    public Clock getClock() {
        return clock;
    }
}
