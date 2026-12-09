package com.lattecosmos.brb.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Pure unit tests — no Spring, no database, runs in milliseconds. */
class StatusResolverTest {

    private static final Instant NOW = Instant.parse("2026-12-09T01:00:00Z");
    private final StatusResolver resolver = new StatusResolver(Duration.ofMinutes(10));

    private static Session manual(Activity a, Privacy p, String note, int startedMinAgo, int endsInMin) {
        return new Session(StatusType.MANUAL, a, note, p,
                NOW.minus(Duration.ofMinutes(startedMinAgo)), NOW.plus(Duration.ofMinutes(endsInMin)));
    }

    private static Session drivingSince(int minAgo) {
        return new Session(StatusType.DRIVING, null, null, null, NOW.minus(Duration.ofMinutes(minAgo)), null);
    }

    private static Session drivingEnded(int minAgo) {
        return new Session(StatusType.DRIVING, null, null, null,
                NOW.minus(Duration.ofMinutes(minAgo + 20)), NOW.minus(Duration.ofMinutes(minAgo)));
    }

    @Test
    void nothingSet_isIdle() {
        ViewerStatus s = resolver.resolve(null, null, NOW);
        assertEquals(Scene.IDLE, s.scene());
        assertNull(s.endsAt());
    }

    @Test
    void detailed_showsActivityNoteAndEndTime() {
        Session m = manual(Activity.LEETCODE, Privacy.DETAILED, "  two sum  ", 5, 40);
        ViewerStatus s = resolver.resolve(null, m, NOW);
        assertEquals(Scene.LEETCODE, s.scene());
        assertEquals("Doing LeetCode", s.headline());
        assertEquals("two sum", s.note());
        assertEquals(m.endAt(), s.endsAt());
    }

    @Test
    void vague_hidesActivityAndNote() {
        ViewerStatus s = resolver.resolve(null, manual(Activity.LEETCODE, Privacy.VAGUE, "secret", 5, 40), NOW);
        assertEquals(Scene.FOCUS, s.scene());
        assertNull(s.note());
    }

    @Test
    void timeOnly_showsOnlyCountdown() {
        Session m = manual(Activity.STUDY, Privacy.TIME_ONLY, "secret", 5, 40);
        ViewerStatus s = resolver.resolve(null, m, NOW);
        assertEquals(Scene.HIDDEN, s.scene());
        assertNull(s.note());
        assertEquals(m.endAt(), s.endsAt());
    }

    @Test
    void driving_overridesManual() {
        ViewerStatus s = resolver.resolve(drivingSince(3), manual(Activity.CODING, Privacy.DETAILED, null, 5, 40), NOW);
        assertEquals(Scene.DRIVING, s.scene());
        assertNull(s.endsAt());
    }

    @Test
    void afterDriving_unexpiredManualComesBack() {
        ViewerStatus s = resolver.resolve(drivingEnded(1), manual(Activity.CODING, Privacy.DETAILED, null, 30, 40), NOW);
        assertEquals(Scene.CODING, s.scene());
    }

    @Test
    void manualJustExpired_showsJustDone() {
        ViewerStatus s = resolver.resolve(null, manual(Activity.STUDY, Privacy.DETAILED, null, 50, -3), NOW);
        assertEquals(Scene.JUST_DONE, s.scene());
        assertEquals("Just finished — replying soon", s.headline());
    }

    @Test
    void justParked_whenDrivingEndedMostRecently() {
        ViewerStatus s = resolver.resolve(drivingEnded(2), manual(Activity.STUDY, Privacy.DETAILED, null, 60, -8), NOW);
        assertEquals(Scene.JUST_DONE, s.scene());
        assertEquals("Just parked — replying soon", s.headline());
    }

    @Test
    void longAfterEnding_isIdle() {
        ViewerStatus s = resolver.resolve(drivingEnded(30), manual(Activity.STUDY, Privacy.DETAILED, null, 90, -25), NOW);
        assertEquals(Scene.IDLE, s.scene());
    }

    @Test
    void endingExactlyNow_countsAsEnded() {
        ViewerStatus s = resolver.resolve(null, manual(Activity.STUDY, Privacy.DETAILED, null, 30, 0), NOW);
        assertEquals(Scene.JUST_DONE, s.scene());
    }
}
