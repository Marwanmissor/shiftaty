package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.LinkedHashMap;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The prayer times come from the source exactly as it writes them, so what is tested here is that they are read,
 * formatted, ordered and matched to a shift without ever being recomputed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PrayerTest {

    static final String MONTH = "{"
        + "\"data\":["
        + "{\"timings\":{\"Fajr\":\"05:01 (EET)\",\"Sunrise\":\"06:25 (EET)\",\"Dhuhr\":\"11:59 (EET)\",\"Asr\":\"15:00 (EET)\",\"Maghrib\":\"17:30 (EET)\",\"Isha\":\"19:00 (EET)\"},"
        + "\"date\":{\"gregorian\":{\"date\":\"01-12-2026\"}}},"
        + "{\"timings\":{\"Fajr\":\"05:02 (EET)\",\"Dhuhr\":\"11:59 (EET)\",\"Asr\":\"15:00 (EET)\",\"Maghrib\":\"17:30 (EET)\",\"Isha\":\"19:01 (EET)\"},"
        + "\"date\":{\"gregorian\":{\"date\":\"02-12-2026\"}}},"
        + "{\"timings\":{\"Fajr\":\"bad\",\"Dhuhr\":\"11:59 (EET)\",\"Asr\":\"15:00 (EET)\",\"Maghrib\":\"17:30 (EET)\",\"Isha\":\"19:01 (EET)\"},"
        + "\"date\":{\"gregorian\":{\"date\":\"03-12-2026\"}}}"
        + "]}";

    @Test public void readsAMonthKeyedByTheDayItBelongsTo() {
        LinkedHashMap<String, String[]> m = Prayer.parseMonth(MONTH);
        assertEquals(2, m.size());                                  // the third day has a time that is not a time
        assertTrue(m.containsKey("2026-12-01"));
        assertTrue(m.containsKey("2026-12-02"));
        assertEquals("05:01", m.get("2026-12-01")[0]);               // the zone suffix is not part of the time
        assertEquals("19:00", m.get("2026-12-01")[4]);
        assertEquals("05:02", m.get("2026-12-02")[0]);
    }

    @Test public void anAnswerThatIsNotAMonthIsEmptyNotBroken() {
        assertTrue(Prayer.parseMonth(null).isEmpty());
        assertTrue(Prayer.parseMonth("").isEmpty());
        assertTrue(Prayer.parseMonth("{\"data\":[]}").isEmpty());
        assertTrue(Prayer.parseMonth("not json").isEmpty());
    }

    @Test public void theDayKeyIsTheSourcesFormatReversed() {
        assertEquals("2026-12-01", Prayer.key("01-12-2026"));
        assertNull(Prayer.key("2026-12-01"));       // the source never writes it that way, so it is not guessed at
        assertNull(Prayer.key("1-12-2026"));
        assertNull(Prayer.key(null));
        assertEquals("2026-12", Prayer.monthOf("2026-12-01"));
        assertEquals("", Prayer.monthOf(null));
    }

    @Test public void aTimeIsReadToMinutesAndWrittenTheWayHeReadsAClock() {
        assertEquals(301, Prayer.min("05:01 (EET)"));
        assertEquals(0, Prayer.min("00:00"));
        assertEquals(1439, Prayer.min("23:59"));
        assertEquals(-1, Prayer.min("bad"));
        assertEquals(-1, Prayer.min(null));
        assertEquals("6:18 PM", Prayer.fmt12("18:18", false));
        assertEquals("5:01 ص", Prayer.fmt12("05:01", true));
        assertEquals("12:00 م", Prayer.fmt12("12:00", true));
        assertEquals("12:00 AM", Prayer.fmt12("00:00", false));
    }

    @Test public void theNextPrayerIsTheFirstOneStillToCome() {
        String[] t = {"05:01", "11:59", "15:00", "17:30", "19:00"};
        assertEquals(0, Prayer.next(t, 0));
        assertEquals(0, Prayer.next(t, 300));
        assertEquals(1, Prayer.next(t, 301));      // exactly at Fajr is no longer "next"
        assertEquals(4, Prayer.next(t, 1079));
        assertEquals(-1, Prayer.next(t, 1140));    // all five have passed
        assertEquals(-1, Prayer.next(null, 100));
    }

    @Test public void aPrayerIsInsideAShiftOnlyWhenItsClockTimeFallsInIt() {
        assertTrue(Prayer.insideShift(300, 0, 720));        // fajr inside a day shift
        assertFalse(Prayer.insideShift(1300, 0, 720));      // asr after it ended
        assertTrue(Prayer.insideShift(300, 1200, 1800));    // fajr inside a night shift, next morning
        assertTrue(Prayer.insideShift(1200, 1200, 1800));   // at the very start of the night
        assertFalse(Prayer.insideShift(1140, 1200, 1800));  // just before it
    }

    @Test public void theAddressIsTheOneThatWasVerified() {
        String u = PrayerCache.url("2026-12");
        assertTrue(u, u.contains("/calendarByCity/2026/12"));
        assertTrue(u, u.contains("city=Cairo"));
        assertTrue(u, u.contains("country=Egypt"));
        assertTrue(u, u.contains("method=5"));
    }
}
