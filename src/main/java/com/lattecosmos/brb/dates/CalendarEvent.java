package com.lattecosmos.brb.dates;

import java.time.Instant;

/** Framework-free view of one date plan, used for .ics files, links and email text. */
public record CalendarEvent(
        String uid,
        String title,
        String location,
        String note,
        Instant startAt,
        Instant endAt
) {
}
