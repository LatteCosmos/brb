package com.lattecosmos.brb.dates;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure unit tests for calendar files, Google links, reminders and email text. */
class DatesLogicTest {

    // Sun 13 Dec 2026, 6:30 pm Sydney (UTC+11) = 07:30 UTC
    private static final Instant START = Instant.parse("2026-12-13T07:30:00Z");
    private static final Instant END = START.plus(Duration.ofHours(3));
    private static final CalendarEvent EVENT =
            new CalendarEvent("abc123", "Dinner, then gelato", "Newtown; King St", "Book table\nfor 2", START, END);

    // ---------- .ics ----------

    @Test
    void ics_hasRequiredFieldsAndCrlf() {
        String ics = IcsWriter.single(EVENT, Instant.parse("2026-12-09T00:00:00Z"));
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"));
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"));
        assertTrue(ics.contains("\r\nUID:abc123@brb\r\n"));
        assertTrue(ics.contains("\r\nDTSTART:20261213T073000Z\r\n"));
        assertTrue(ics.contains("\r\nDTEND:20261213T103000Z\r\n"));
        assertFalse(ics.replace("\r\n", "").contains("\n"));
    }

    @Test
    void ics_escapesSpecialCharacters() {
        String ics = IcsWriter.single(EVENT, START);
        assertTrue(ics.contains("SUMMARY:Dinner\\, then gelato\r\n"));
        assertTrue(ics.contains("LOCATION:Newtown\\; King St\r\n"));
        assertTrue(ics.contains("DESCRIPTION:Book table\\nfor 2\r\n"));
    }

    @Test
    void ics_foldsLongLinesAt75Bytes_withoutSplittingEmoji() {
        String longTitle = "💕".repeat(40); // 160 bytes
        CalendarEvent e = new CalendarEvent("x", longTitle, null, null, START, END);
        String ics = IcsWriter.single(e, START);
        for (String physical : ics.split("\r\n")) {
            assertTrue(physical.getBytes(StandardCharsets.UTF_8).length <= 75);
        }
        String unfolded = ics.replace("\r\n ", "");
        assertTrue(unfolded.contains("SUMMARY:" + longTitle + "\r\n"));
    }

    @Test
    void feed_containsAllEventsAndName() {
        CalendarEvent other = new CalendarEvent("def456", "Picnic", null, null, START.plus(Duration.ofDays(7)),
                START.plus(Duration.ofDays(7)).plus(Duration.ofHours(2)));
        String ics = IcsWriter.feed(List.of(EVENT, other), START, "Our dates 💕");
        assertTrue(ics.contains("X-WR-CALNAME:Our dates 💕\r\n"));
        assertEquals(2, ics.split("BEGIN:VEVENT", -1).length - 1);
    }

    // ---------- Google link ----------

    @Test
    void googleLink_isEncoded() {
        String url = CalendarLinks.google(EVENT);
        assertTrue(url.startsWith("https://calendar.google.com/calendar/render?action=TEMPLATE"));
        assertTrue(url.contains("&text=Dinner%2C%20then%20gelato"));
        assertTrue(url.contains("&dates=20261213T073000Z/20261213T103000Z"));
        assertTrue(url.contains("&location=Newtown%3B%20King%20St"));
    }

    // ---------- reminders ----------

    private static Instant before(Duration d) {
        return START.minus(d);
    }

    @Test
    void initial_planMadeWeeksAhead_needsBothReminders() {
        ReminderPolicy.Flags f = ReminderPolicy.initial(START, before(Duration.ofDays(10)));
        assertFalse(f.dayBeforeDone());
        assertFalse(f.soonDone());
    }

    @Test
    void initial_planMadeThreeHoursAhead_skipsDayBefore() {
        ReminderPolicy.Flags f = ReminderPolicy.initial(START, before(Duration.ofHours(3)));
        assertTrue(f.dayBeforeDone());
        assertFalse(f.soonDone());
    }

    @Test
    void decide_tooEarly_sendsNothing() {
        ReminderPolicy.Decision d = ReminderPolicy.decide(START, new ReminderPolicy.Flags(false, false), before(Duration.ofHours(30)));
        assertNull(d.send());
    }

    @Test
    void decide_dayBeforeWindow_sendsDayBefore() {
        ReminderPolicy.Decision d = ReminderPolicy.decide(START, new ReminderPolicy.Flags(false, false), before(Duration.ofHours(23)));
        assertEquals(ReminderPolicy.Kind.DAY_BEFORE, d.send());
        assertTrue(d.flags().dayBeforeDone());
        assertFalse(d.flags().soonDone());
    }

    @Test
    void decide_bothOverdue_sendsOnlySoon() {
        ReminderPolicy.Decision d = ReminderPolicy.decide(START, new ReminderPolicy.Flags(false, false), before(Duration.ofMinutes(90)));
        assertEquals(ReminderPolicy.Kind.SOON, d.send());
        assertTrue(d.flags().dayBeforeDone());
        assertTrue(d.flags().soonDone());
    }

    @Test
    void decide_afterStart_sendsNothing() {
        ReminderPolicy.Decision d = ReminderPolicy.decide(START, new ReminderPolicy.Flags(true, false), START.plusSeconds(60));
        assertNull(d.send());
    }

    // ---------- email text ----------

    @Test
    void emails_useLocalTimeAndLowercaseAmPm() {
        DateEmails emails = new DateEmails(ZoneId.of("Australia/Sydney"), "https://example.com/?k=x");
        assertEquals("Sun 13 Dec, 6:30 pm – 9:30 pm", emails.when(START, END));
        DateEmails.Email created = emails.created(EVENT, "Sam");
        assertEquals("💕 New date: Dinner, then gelato", created.subject());
        assertTrue(created.body().startsWith("Sam planned a date!"));
        assertTrue(created.body().contains("(Sydney time)"));
        assertTrue(created.body().contains("All plans: https://example.com/?k=x"));
        assertEquals("⏰ Tomorrow: Dinner, then gelato", emails.reminder(EVENT, ReminderPolicy.Kind.DAY_BEFORE).subject());
    }

    @Test
    void emails_overMidnightShowsBothDays() {
        DateEmails emails = new DateEmails(ZoneId.of("Australia/Sydney"), null);
        String when = emails.when(START, START.plus(Duration.ofHours(7)));
        assertEquals("Sun 13 Dec, 6:30 pm – Mon 14 Dec, 1:30 am", when);
    }
}
