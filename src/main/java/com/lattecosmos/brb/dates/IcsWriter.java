package com.lattecosmos.brb.dates;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Writes iCalendar (RFC 5545) text by hand — the format is small enough that a library isn't needed.
 * Rules that matter: CRLF line endings, lines folded at 75 bytes, and escaping of \ ; , and newlines.
 */
public final class IcsWriter {

    private static final DateTimeFormatter UTC =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final String PRODID = "-//brb//date plans//EN";
    private static final int MAX_LINE_BYTES = 75;

    private IcsWriter() {
    }

    /** One event — opened from an email attachment or the "Add to calendar" button. */
    public static String single(CalendarEvent event, Instant now) {
        return calendar(List.of(event), now, null);
    }

    /** All events — the URL a calendar app subscribes to, so new plans appear by themselves. */
    public static String feed(List<CalendarEvent> events, Instant now, String calendarName) {
        return calendar(events, now, calendarName);
    }

    private static String calendar(List<CalendarEvent> events, Instant now, String calendarName) {
        StringBuilder sb = new StringBuilder();
        line(sb, "BEGIN:VCALENDAR");
        line(sb, "VERSION:2.0");
        line(sb, "PRODID:" + PRODID);
        line(sb, "CALSCALE:GREGORIAN");
        line(sb, "METHOD:PUBLISH");
        if (calendarName != null) {
            line(sb, "X-WR-CALNAME:" + escape(calendarName));
            line(sb, "REFRESH-INTERVAL;VALUE=DURATION:PT1H");
            line(sb, "X-PUBLISHED-TTL:PT1H");
        }
        for (CalendarEvent e : events) {
            line(sb, "BEGIN:VEVENT");
            line(sb, "UID:" + e.uid() + "@brb");
            line(sb, "DTSTAMP:" + UTC.format(now));
            line(sb, "DTSTART:" + UTC.format(e.startAt()));
            line(sb, "DTEND:" + UTC.format(e.endAt()));
            line(sb, "SUMMARY:" + escape(e.title()));
            if (notBlank(e.location())) {
                line(sb, "LOCATION:" + escape(e.location()));
            }
            if (notBlank(e.note())) {
                line(sb, "DESCRIPTION:" + escape(e.note()));
            }
            line(sb, "BEGIN:VALARM");
            line(sb, "ACTION:DISPLAY");
            line(sb, "DESCRIPTION:" + escape(e.title()));
            line(sb, "TRIGGER:-PT2H");
            line(sb, "END:VALARM");
            line(sb, "END:VEVENT");
        }
        line(sb, "END:VCALENDAR");
        return sb.toString();
    }

    static String escape(String text) {
        return text
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    /** Appends one content line, folding it so no physical line is longer than 75 bytes (UTF-8). */
    static void line(StringBuilder sb, String content) {
        int bytes = 0;
        for (int i = 0; i < content.length(); ) {
            int cp = content.codePointAt(i);
            int len = utf8Length(cp);
            if (bytes + len > MAX_LINE_BYTES) {
                sb.append("\r\n ");
                bytes = 1; // the leading space counts
            }
            sb.appendCodePoint(cp);
            bytes += len;
            i += Character.charCount(cp);
        }
        sb.append("\r\n");
    }

    private static int utf8Length(int codePoint) {
        if (codePoint < 0x80) return 1;
        if (codePoint < 0x800) return 2;
        if (codePoint < 0x10000) return 3;
        return 4;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
