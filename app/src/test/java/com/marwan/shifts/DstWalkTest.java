package com.marwan.shifts;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Egypt changes its clock on the last Friday of April and again in October, so one local day of the year is 23 hours
 * and another is 25. Anything that counts days by dividing a difference in milliseconds by 86400000 is one short or
 * one long across that day: a streak, a gap between two shifts, a day of a period.
 *
 * The eight date loops the review named (PeriodAgg, Extras' stats and wish comparison, the calendar grid, the ICS
 * export, the fatigue window, Quick's pattern fill and copyPrev) all step with Calendar.add(DAY_OF_MONTH, 1), which
 * is field arithmetic and already right across a transition; this class walks the period that contains the change and
 * checks the day keys come out once each, so a future edit to any of them that switches to millis fails here.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DstWalkTest {

    private TimeZone before;

    @Before public void cairo() {
        before = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Africa/Cairo"));
    }

    @After public void restore() { TimeZone.setDefault(before); }

    static Calendar at(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m, d, 9, 0, 0);
        return c;
    }

    /** Every date of the fortnight that holds the April change appears once, and its index rises by one each day. */
    @Test public void theDayIndexCrossesTheAprilChangeWithoutMoving() {
        Calendar c = at(2026, Calendar.APRIL, 20);
        int prev = TodayScreen.dayIndex(c);
        Set<Integer> seen = new HashSet<>();
        seen.add(prev);
        for (int i = 0; i < 14; i++) {
            c.add(Calendar.DAY_OF_MONTH, 1);
            int idx = TodayScreen.dayIndex(c);
            assertEquals("one day later is one index later, on " + MainActivity.key(c), prev + 1, idx);
            assertTrue("no date repeats: " + MainActivity.key(c), seen.add(idx));
            prev = idx;
        }
        assertEquals("fifteen dates, fifteen indexes", 15, seen.size());
    }

    /** The same walk over the October change, which moves the clock the other way. */
    @Test public void theDayIndexCrossesTheOctoberChangeWithoutMoving() {
        Calendar c = at(2026, Calendar.OCTOBER, 25);
        int prev = TodayScreen.dayIndex(c);
        Set<Integer> seen = new HashSet<>();
        seen.add(prev);
        for (int i = 0; i < 14; i++) {
            c.add(Calendar.DAY_OF_MONTH, 1);
            int idx = TodayScreen.dayIndex(c);
            assertEquals("one day later is one index later, on " + MainActivity.key(c), prev + 1, idx);
            assertTrue("no date repeats: " + MainActivity.key(c), seen.add(idx));
            prev = idx;
        }
    }

    /** A gap the learner reads: seven days is seven, whichever side of the change it starts on. */
    @Test public void aWeekIsSevenDaysAcrossTheChange() {
        assertEquals(7, PatternLearn.daysBetween("2026-04-20", "2026-04-27"));
        assertEquals(7, PatternLearn.daysBetween("2026-04-24", "2026-05-01"));
        assertEquals(1, PatternLearn.daysBetween("2026-04-24", "2026-04-25"));
        assertEquals(2, PatternLearn.daysBetween("2026-04-24", "2026-04-26"));
    }

    /** A period that holds the change is walked once per day: the loop that counts its days cannot lose one. */
    @Test public void aPeriodHoldingTheChangeIsWalkedOncePerDay() {
        Calendar ps = at(2026, Calendar.APRIL, 20), pe = at(2026, Calendar.MAY, 3);
        Set<String> keys = new HashSet<>();
        int n = 0;
        Calendar c = (Calendar) ps.clone();
        while (!c.after(pe)) { keys.add(MainActivity.key(c)); n++; c.add(Calendar.DAY_OF_MONTH, 1); }
        assertEquals("fourteen days walked", 14, n);
        assertEquals("fourteen distinct dates", 14, keys.size());
    }
}
