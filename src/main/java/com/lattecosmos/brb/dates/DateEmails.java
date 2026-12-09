package com.lattecosmos.brb.dates;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Writes the email text for date plans. Pure, so the wording can be tested. */
public final class DateEmails {

    public record Email(String subject, String body) {
    }

    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final ZoneId zone;
    private final String viewerLink; // may be null

    public DateEmails(ZoneId zone, String viewerLink) {
        this.zone = zone;
        this.viewerLink = viewerLink;
    }

    /** e.g. "Sat 13 Dec, 6:30 pm – 9:30 pm" (or with both days if it runs past midnight). */
    public String when(Instant start, Instant end) {
        ZonedDateTime s = start.atZone(zone);
        ZonedDateTime e = end.atZone(zone);
        String endText = s.toLocalDate().equals(e.toLocalDate()) ? TIME.format(e) : DAY_TIME.format(e);
        return lowerAmPm(DAY_TIME.format(s)) + " – " + lowerAmPm(endText);
    }

    public Email created(CalendarEvent e, String byName) {
        String body = byName + " planned a date! 💕\n\n"
                + details(e)
                + "\nAdd it to your calendar:\n"
                + "• iPhone / Apple Calendar: open the attached date.ics\n"
                + "• Google Calendar: " + CalendarLinks.google(e) + "\n"
                + "\nWe'll remind you both the day before and 2 hours before."
                + footer();
        return new Email("💕 New date: " + e.title(), body);
    }

    public Email reminder(CalendarEvent e, ReminderPolicy.Kind kind) {
        String lead = kind == ReminderPolicy.Kind.DAY_BEFORE ? "Tomorrow" : "In 2 hours";
        String body = lead + ": " + e.title() + " ⏰\n\n" + details(e) + footer();
        return new Email("⏰ " + lead + ": " + e.title(), body);
    }

    public Email cancelled(CalendarEvent e, String byName) {
        String body = byName + " cancelled this date plan:\n\n"
                + details(e)
                + "\nIf you added it to your calendar by hand, you can delete it there."
                + "\n(Subscribed calendars update by themselves.)"
                + footer();
        return new Email("❌ Date cancelled: " + e.title(), body);
    }

    private String details(CalendarEvent e) {
        StringBuilder sb = new StringBuilder();
        sb.append("What:  ").append(e.title()).append('\n');
        sb.append("When:  ").append(when(e.startAt(), e.endAt())).append(" (").append(zoneLabel()).append(")\n");
        if (e.location() != null && !e.location().isBlank()) {
            sb.append("Where: ").append(e.location()).append('\n');
        }
        if (e.note() != null && !e.note().isBlank()) {
            sb.append("Note:  ").append(e.note()).append('\n');
        }
        return sb.toString();
    }

    private String footer() {
        return viewerLink == null ? "" : "\n\nAll plans: " + viewerLink;
    }

    private String zoneLabel() {
        String id = zone.getId();
        int slash = id.lastIndexOf('/');
        return (slash >= 0 ? id.substring(slash + 1) : id).replace('_', ' ') + " time";
    }

    private static String lowerAmPm(String s) {
        return s.replace("AM", "am").replace("PM", "pm");
    }
}
