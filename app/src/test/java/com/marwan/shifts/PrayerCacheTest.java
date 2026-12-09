package com.marwan.shifts;

import static org.junit.Assert.*;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;

/**
 * Prayer times are the one thing in the app that has to work while he is asleep, so the cache is tested the way it
 * is used: the sync writes one month and then the next one, and both have to still be there afterwards.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PrayerCacheTest {

    static android.content.SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", 0);
    }

    /** A whole month of plausible times, the shape the source gives. */
    static LinkedHashMap<String, String[]> month(int year, int mon, int dayOfMonth) {
        LinkedHashMap<String, String[]> out = new LinkedHashMap<>();
        java.util.GregorianCalendar g = new java.util.GregorianCalendar(year, mon - 1, 1);
        int n = g.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        for (int d = 1; d <= n; d++) {
            String k = year + "-" + (mon < 10 ? "0" + mon : String.valueOf(mon)) + "-" + (d < 10 ? "0" + d : String.valueOf(d));
            String[] v = new String[Prayer.KEY.length];
            for (int i = 0; i < v.length; i++) v[i] = "0" + (5 + i) + ":07";
            out.put(k, v);
        }
        return out;
    }

    /**
     * The sync fetches this month and then the next one, one save each. The second save used to drop the first, so
     * the month on screen lost its times and its alarms until the next sync.
     */
    @Test public void fetchingTheNextMonthKeepsThisOne() {
        sp().edit().clear().commit();
        PrayerCache.save(sp(), "2026-12", month(2026, 12, 1));
        assertTrue("the month on screen is covered", PrayerCache.covers(sp(), "2026-12"));
        PrayerCache.save(sp(), "2027-01", month(2027, 1, 1));
        assertTrue("and it is still covered after the next month was fetched", PrayerCache.covers(sp(), "2026-12"));
        assertTrue(PrayerCache.covers(sp(), "2027-01"));
        assertNotNull("a day in December still has its times", PrayerCache.day(sp(), "2026-12-15"));
        assertNotNull(PrayerCache.day(sp(), "2027-01-15"));
        assertEquals("the day's first time survived the round trip", "05:07", PrayerCache.day(sp(), "2026-12-15")[0]);
    }

    /** A month that arrived half-written is not covered, so the next sync fetches it again instead of trusting it. */
    @Test public void aHalfWrittenMonthIsNotCovered() {
        sp().edit().clear().commit();
        LinkedHashMap<String, String[]> partial = month(2026, 12, 1);
        LinkedHashMap<String, String[]> few = new LinkedHashMap<>();
        int i = 0;
        for (java.util.Map.Entry<String, String[]> e : partial.entrySet()) {
            if (i++ >= 3) break;
            few.put(e.getKey(), e.getValue());
        }
        PrayerCache.save(sp(), "2026-12", few);
        assertNotNull("the days that came are there", PrayerCache.day(sp(), "2026-12-01"));
        assertFalse("but the month does not count as covered", PrayerCache.covers(sp(), "2026-12"));
    }

    /** "05:" is not a time: it used to throw and take the whole month with it. */
    @Test public void aTruncatedTimeIsNotATimeAndDoesNotTakeTheMonth() {
        assertEquals(-1, Prayer.min("05:"));
        assertEquals(-1, Prayer.min("05:7"));
        assertEquals(-1, Prayer.min(""));
        assertEquals(307, Prayer.min("05:07"));
        assertEquals(307, Prayer.min("05:07 (EET)"));
        sp().edit().clear().commit();
        LinkedHashMap<String, String[]> m = month(2026, 12, 1);
        String[] broken = new String[Prayer.KEY.length];
        for (int i = 0; i < broken.length; i++) broken[i] = "05:";
        m.put("2026-12-20", broken);
        PrayerCache.save(sp(), "2026-12", m);
        assertNull("the broken day is skipped", PrayerCache.day(sp(), "2026-12-20"));
        assertNotNull("and the rest of the month is still there", PrayerCache.day(sp(), "2026-12-21"));
    }
}
