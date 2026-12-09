package com.lattecosmos.brb.domain;

import java.time.Instant;

/**
 * Exactly what his page receives — already filtered by my privacy choice.
 * It never contains anything I didn't choose to share.
 *
 * @param headline short English line, e.g. "Doing LeetCode"
 * @param note     my optional note, only present when privacy = DETAILED
 * @param endsAt   when I expect to be back (null while driving or idle)
 */
public record ViewerStatus(
        Scene scene,
        String headline,
        String emoji,
        String note,
        Instant endsAt
) {
}
