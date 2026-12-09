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
}
