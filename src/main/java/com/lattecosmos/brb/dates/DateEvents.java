package com.lattecosmos.brb.dates;

/** Published inside transactions; DateNotifications emails both of us after the commit. */
public final class DateEvents {

    private DateEvents() {
    }

    public record Created(CalendarEvent event, Person by) {
    }

    public record Cancelled(CalendarEvent event, Person by) {
    }
}
