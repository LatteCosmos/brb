package com.lattecosmos.brb.dates;

import java.time.Duration;
import java.time.Instant;

/**
 * Decides when reminder emails go out: the day before, and 2 hours before.
 * Pure logic so it can be unit-tested with fixed times.
 */
public final class ReminderPolicy {

    public static final Duration DAY_BEFORE = Duration.ofHours(24);
    public static final Duration SOON = Duration.ofHours(2);

    public enum Kind { DAY_BEFORE, SOON }

    /** Which reminders are already done (sent, or skipped on purpose). */
    public record Flags(boolean dayBeforeDone, boolean soonDone) {
    }

    /** @param send the reminder to email now, or null for none */
    public record Decision(Kind send, Flags flags) {
    }

    private ReminderPolicy() {
    }

    /**
     * For a brand-new plan: reminders whose moment has already passed are skipped,
     * because the "new date plan" email just went out anyway.
     */
    public static Flags initial(Instant start, Instant now) {
        return new Flags(
                !now.isBefore(start.minus(DAY_BEFORE)),
                !now.isBefore(start.minus(SOON)));
    }

    /** Called every minute by the reminder job. Sends at most one reminder per plan per run. */
    public static Decision decide(Instant start, Flags flags, Instant now) {
        if (!now.isBefore(start)) {
            return new Decision(null, new Flags(true, true));
        }
        if (!flags.soonDone() && !now.isBefore(start.minus(SOON))) {
            // If both are overdue (e.g. the server was asleep), only the closer one is useful.
            return new Decision(Kind.SOON, new Flags(true, true));
        }
        if (!flags.dayBeforeDone() && !now.isBefore(start.minus(DAY_BEFORE))) {
            return new Decision(Kind.DAY_BEFORE, new Flags(true, flags.soonDone()));
        }
        return new Decision(null, flags);
    }
}
