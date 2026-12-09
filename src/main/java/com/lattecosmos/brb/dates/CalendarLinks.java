package com.lattecosmos.brb.dates;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** "Add to Google Calendar" links — no API key or sign-in needed, Google just pre-fills the form. */
public final class CalendarLinks {

    private static final DateTimeFormatter UTC =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private CalendarLinks() {
    }

    public static String google(CalendarEvent e) {
        StringBuilder url = new StringBuilder("https://calendar.google.com/calendar/render?action=TEMPLATE")
                .append("&text=").append(encode(e.title()))
                .append("&dates=").append(UTC.format(e.startAt())).append('/').append(UTC.format(e.endAt()));
        if (e.location() != null && !e.location().isBlank()) {
            url.append("&location=").append(encode(e.location()));
        }
        if (e.note() != null && !e.note().isBlank()) {
            url.append("&details=").append(encode(e.note()));
        }
        return url.toString();
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
