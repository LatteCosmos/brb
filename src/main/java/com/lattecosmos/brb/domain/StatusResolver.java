package com.lattecosmos.brb.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * The core rule of the app, kept free of Spring so it is trivial to unit-test.
 *
 * <pre>
 * Priority:  DRIVING (automatic)  >  my manual status  >  "just finished"  >  idle
 * </pre>
 *
 * Driving overrides a manual status but does not delete it: when driving stops and the
 * manual status hasn't expired yet, it simply shows again.
 */
public final class StatusResolver {

    private final Duration justFinishedWindow;

    public StatusResolver(Duration justFinishedWindow) {
        this.justFinishedWindow = justFinishedWindow;
    }

    /**
     * @param latestDriving most recent DRIVING session, or null
     * @param latestManual  most recent MANUAL session, or null
     */
    public ViewerStatus resolve(Session latestDriving, Session latestManual, Instant now) {
        if (latestDriving != null && latestDriving.isActiveAt(now)) {
            return new ViewerStatus(Scene.DRIVING, "Driving", "🚗", null, null);
        }
        if (latestManual != null && latestManual.isActiveAt(now)) {
            return forManual(latestManual);
        }
        Session recentlyEnded = mostRecentlyEnded(latestDriving, latestManual);
        if (recentlyEnded != null && endedWithinWindow(recentlyEnded, now)) {
            return recentlyEnded.type() == StatusType.DRIVING
                    ? new ViewerStatus(Scene.JUST_DONE, "Just parked — replying soon", "🅿️", null, null)
                    : new ViewerStatus(Scene.JUST_DONE, "Just finished — replying soon", "💬", null, null);
        }
        return new ViewerStatus(Scene.IDLE, "Free-ish", "☁️", null, null);
    }

    private static ViewerStatus forManual(Session s) {
        Privacy privacy = s.privacy() == null ? Privacy.DETAILED : s.privacy();
        return switch (privacy) {
            case DETAILED -> new ViewerStatus(
                    Scene.of(s.activity()), s.activity().enLabel(), s.activity().emoji(),
                    blankToNull(s.note()), s.endAt());
            case VAGUE -> new ViewerStatus(Scene.FOCUS, "In focus mode", "🎧", null, s.endAt());
            case TIME_ONLY -> new ViewerStatus(Scene.HIDDEN, "Busy for a bit", "⏳", null, s.endAt());
        };
    }

    private static Session mostRecentlyEnded(Session a, Session b) {
        if (a == null || a.endAt() == null) {
            return (b == null || b.endAt() == null) ? null : b;
        }
        if (b == null || b.endAt() == null) {
            return a;
        }
        return a.endAt().isAfter(b.endAt()) ? a : b;
    }

    private boolean endedWithinWindow(Session s, Instant now) {
        return !s.endAt().isAfter(now) && !s.endAt().plus(justFinishedWindow).isBefore(now);
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.strip();
    }
}
