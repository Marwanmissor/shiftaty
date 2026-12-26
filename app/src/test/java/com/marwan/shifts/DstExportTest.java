package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;
import static org.junit.Assert.*;

/**
 * Egypt's spring-forward skips 00:00 to 00:59 on the last Friday of April, so a period walked at midnight loses its
 * last day: every cursor after the jump is an hour late, and the 30th compares as after the period's end. The
 * exports walk the month that way, so a real day of his roster fell out of anything he shared.
 *
 * This pins the mechanism and the fix: the same walk, at midnight and at noon, over April 2026 in Cairo.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DstExportTest {

    /** The zone this test borrowed, put back whatever happens: a test that leaves Cairo behind changes the next one. */
    private TimeZone was;

    @org.junit.Before public void borrowCairo() {
        was = TimeZone.getDefault();
    }

    @org.junit.After public void putItBack() {
        if (was != null) TimeZone.setDefault(was);
    }

    static Calendar at(int y, int m, int d) {
        Calendar c = new GregorianCalendar(TimeZone.getTimeZone("Africa/Cairo"));
        c.clear();
        c.set(y, m, d, 0, 0, 0);
        return c;
    }

    static int walk(Calendar from, Calendar to) {
        int n = 0;
        Calendar c = (Calendar) from.clone();
        while (!c.after(to)) { n++; c.add(Calendar.DAY_OF_MONTH, 1); }
        return n;
    }

    @Test public void aMidnightWalkLosesTheLastDayOfAprilAndANoonWalkDoesNot() {
        Calendar ps = at(2026, Calendar.APRIL, 1), pe = at(2026, Calendar.APRIL, 30);
        assertEquals("a midnight cursor is the bug: it loses a day across the jump", 29, walk(ps, pe));
        assertEquals("the noon cursor the exports now use keeps all thirty",
                30, walk(DataLayer.dayCursor(ps), DataLayer.dayCursor(pe)));
    }

    @Test public void theCursorKeepsTheDayItIsOn() {
        Calendar d = DataLayer.dayCursor(at(2026, Calendar.APRIL, 24));
        assertEquals("the day after the jump is still the 24th", "2026-04-24", DataLayer.key(d));
        d.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals("and the next day is the 25th", "2026-04-25", DataLayer.key(d));
    }

    @Test public void aMonthWithNoJumpIsUnchanged() {
        Calendar ps = at(2026, Calendar.MAY, 1), pe = at(2026, Calendar.MAY, 31);
        assertEquals("thirty-one days either way", 31, walk(ps, pe));
        assertEquals(31, walk(DataLayer.dayCursor(ps), DataLayer.dayCursor(pe)));
    }

    /** The walk the two exports share: April keeps thirty days and ends on the thirtieth. */
    @Test public void theExportWalkKeepsEveryDayOfApril() {
        java.util.List<String> keys = DataLayer.dayKeys(at(2026, Calendar.APRIL, 1), at(2026, Calendar.APRIL, 30));
        assertEquals("thirty days", 30, keys.size());
        assertEquals("from the first", "2026-04-01", keys.get(0));
        assertEquals("to the thirtieth", "2026-04-30", keys.get(29));
    }
}
