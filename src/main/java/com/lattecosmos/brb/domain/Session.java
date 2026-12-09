package com.lattecosmos.brb.domain;

import java.time.Instant;

/**
 * A plain, framework-free snapshot of one status session.
 * The resolver works on this instead of the JPA entity, so the core rules
 * can be unit-tested without Spring or a database.
 *
 * @param endAt null only for a DRIVING session that is still going
 */
public record Session(
        StatusType type,
        Activity activity,
        String note,
        Privacy privacy,
        Instant startAt,
        Instant endAt
) {
    public boolean isActiveAt(Instant now) {
        return endAt == null || endAt.isAfter(now);
    }
}
