package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.Calendar;
import org.junit.Test;

public class PeriodCalcTest {
    static Calendar d(int y, int m, int day) { Calendar c = Calendar.getInstance(); c.clear(); c.set(y, m - 1, day, 15, 30, 0); return c; }
    static String k(Calendar c) { return c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH); }

    @Test public void calendarMonth() {
        Calendar s = PeriodCalc.start(d(2026, 11, 27), 1, 0);
        assertEquals("2026-11-1", k(s));
        assertEquals(0, s.get(Calendar.HOUR_OF_DAY));
        assertEquals("2026-11-30", k(PeriodCalc.end(s)));
    }

    @Test public void midMonthStartBeforeAndAfterTheStartDay() {
        assertEquals("2026-11-15", k(PeriodCalc.start(d(2026, 11, 27), 15, 0)));
        assertEquals("2026-10-15", k(PeriodCalc.start(d(2026, 11, 10), 15, 0)));
        assertEquals("2026-11-14", k(PeriodCalc.end(PeriodCalc.start(d(2026, 10, 20), 15, 0))));
    }

    @Test public void offsetsAndYearWrap() {
        assertEquals("2026-12-15", k(PeriodCalc.start(d(2027, 1, 5), 15, 0)));
        assertEquals("2027-1-14", k(PeriodCalc.end(PeriodCalc.start(d(2027, 1, 5), 15, 0))));
        assertEquals("2026-12-1", k(PeriodCalc.start(d(2026, 11, 27), 1, 1)));
        assertEquals("2026-10-1", k(PeriodCalc.start(d(2026, 11, 27), 1, -1)));
    }

    /**
     * A start day the calendar cannot honour used to move the whole period: 31 in a 28-day month rolled into the
     * next month, and 0 or a negative day into the month before, both without a word.
     */
    @Test public void aStartDayTheCalendarCannotHonourIsClosedAt28And1() {
        // 31 in a month with 28 days used to land on March 3 and move the period with it
        assertEquals("2027-2-28", k(PeriodCalc.start(d(2027, 3, 10), 31, 0)));
        assertEquals("2027-3-27", k(PeriodCalc.end(PeriodCalc.start(d(2027, 3, 10), 31, 0))));
        // the period that holds Feb 10 with a start day of 28 is the one that began on Jan 28
        assertEquals("2027-1-28", k(PeriodCalc.start(d(2027, 2, 10), 30, 0)));
        assertEquals("2027-2-1", k(PeriodCalc.start(d(2027, 2, 10), 0, 0)));
        assertEquals("2027-2-1", k(PeriodCalc.start(d(2027, 2, 10), -5, 0)));
        assertEquals("2027-1-15", k(PeriodCalc.start(d(2027, 2, 10), 15, 0)));
    }
}
