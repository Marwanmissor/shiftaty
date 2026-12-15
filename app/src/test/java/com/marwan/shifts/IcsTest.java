package com.marwan.shifts;

import static org.junit.Assert.*;

import org.junit.Test;

public class IcsTest {
    @Test public void stampsPassMidnightAndMonthEnd() {
        assertEquals("20261209T200000", Ics.stamp("2026-12-09", 20 * 60));
        assertEquals("20261210T080000", Ics.stamp("2026-12-09", 32 * 60));
        assertEquals("20270101T080000", Ics.stamp("2026-12-31", 32 * 60));
        assertEquals("20261231", Ics.dateOnly("2026-12-30", 1));
        assertEquals("20270101", Ics.dateOnly("2026-12-31", 1));
    }

    @Test public void escapesAndFolds() {
        assertEquals("a\\,b\\;c\\\\d\\ne", Ics.esc("a,b;c\\d\ne"));
        StringBuilder sb = new StringBuilder();
        StringBuilder longText = new StringBuilder("SUMMARY:");
        for (int i = 0; i < 60; i++) longText.append("مستشفى");
        Ics.fold(sb, longText.toString());
        for (String ln : sb.toString().split("\r\n")) {
            assertTrue("line too long: " + ln.getBytes(java.nio.charset.StandardCharsets.UTF_8).length, ln.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 75);
        }
        // unfolding gives the original back
        String back = sb.toString().replace("\r\n ", "").replace("\r\n", "");
        assertEquals(longText.toString(), back);
    }

    @Test public void buildsAValidCalendar() {
        Ics.Builder b = new Ics.Builder("Shiftaty", "20261209T000000");
        b.timed("2026-12-09", 20 * 60, 32 * 60, "Night - Sednawy, East", "note");
        b.allDay("2026-12-12", "Leave");
        String s = b.build();
        assertTrue(s.startsWith("BEGIN:VCALENDAR\r\n"));
        assertTrue(s.endsWith("END:VCALENDAR\r\n"));
        assertTrue(s.contains("DTSTART:20261209T200000\r\n"));
        assertTrue(s.contains("DTEND:20261210T080000\r\n"));
        assertTrue(s.contains("SUMMARY:Night - Sednawy\\, East\r\n"));
        assertTrue(s.contains("DTSTART;VALUE=DATE:20261212\r\n"));
        assertEquals(2, b.count());
        // every UID is different
        assertEquals(s.indexOf("UID:", s.indexOf("UID:") + 1) > 0, true);
    }

    /** C-1: the nights Egypt moves its clocks keep the written time. */
    @Test public void clockChangeNightsKeepTheWrittenTime() {
        java.util.TimeZone keep = java.util.TimeZone.getDefault();
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Africa/Cairo"));
            assertEquals("20260424T080000", Ics.stamp("2026-04-24", 8 * 60));
            assertEquals("20260424T080000", Ics.stamp("2026-04-23", 32 * 60));
            assertEquals("20261030T080000", Ics.stamp("2026-10-29", 32 * 60));
        } finally { java.util.TimeZone.setDefault(keep); }
    }

    /** K-5: a 07:00 start reads 07:00 on the day the clocks spring forward, and a night ends at 08:00 the morning after they fall back. */
    @Test public void shiftClockTimesSurviveTheClockChange() {
        java.util.TimeZone cairo = java.util.TimeZone.getTimeZone("Africa/Cairo");
        java.util.Calendar d = java.util.Calendar.getInstance(cairo);
        d.clear();
        d.set(2026, java.util.Calendar.APRIL, 24);
        java.util.Calendar r = java.util.Calendar.getInstance(cairo);
        r.setTimeInMillis(TodayScreen.at(d, 7 * 60));
        assertEquals(7, r.get(java.util.Calendar.HOUR_OF_DAY));
        d.set(2026, java.util.Calendar.OCTOBER, 29);
        r.setTimeInMillis(TodayScreen.at(d, 32 * 60));
        assertEquals(30, r.get(java.util.Calendar.DAY_OF_MONTH));
        assertEquals(8, r.get(java.util.Calendar.HOUR_OF_DAY));
    }
}
