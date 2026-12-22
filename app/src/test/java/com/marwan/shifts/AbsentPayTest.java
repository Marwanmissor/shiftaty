package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.Arrays;
import java.util.Calendar;
import static org.junit.Assert.*;

/**
 * The earnings estimate on a cycle that holds an absent shift. An absent shift is still on the roster and still
 * counts toward the hospital's target, but nobody works it, so the estimate must not price it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AbsentPayTest {

    static MainActivity app() {
        MainActivity a = Beta1CountingTest.install("0");
        // the day shift starts at midnight here: «earned so far» counts a shift that has begun, and with the real
        // 08:00 start this test passed all afternoon and failed after midnight, in CI and here alike
        a.sp.edit().putInt("htu_0", 12).putString("rate", "400").putInt("st_0", 0).commit();
        MainActivity.applyTimes(a.sp);
        return a;
    }

    /** The roster database is one file for the whole run: the period on screen is emptied before it is seeded. */
    static void clearCurrent(MainActivity a) {
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new java.util.ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
    }

    static Calendar day(MainActivity a, int offset) {
        a.periodOffset = 400;
        Calendar d = PeriodCalc.start(a.today(), a.startDay(), 400);
        // the roster database outlives a test class, so the period this one writes in is emptied first
        Calendar c = (Calendar) d.clone();
        while (c.get(Calendar.MONTH) == d.get(Calendar.MONTH) && c.get(Calendar.YEAR) == d.get(Calendar.YEAR)) {
            a.saveShifts(a.key(c), new java.util.ArrayList<int[]>());
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        d.add(Calendar.DAY_OF_MONTH, offset);
        return d;
    }

    static void put(MainActivity a, Calendar d, int kind, int status) {
        a.db().putRaw("d_" + MainActivity.key(d),
                ShiftStore.encode(Arrays.asList(new int[][]{{kind, 0, status, 0}})));
    }

    /** One day worked and one day absent: the estimate pays for the day he worked. */
    @Test public void anAbsentShiftIsNotPaid() {
        MainActivity a = app();
        clearCurrent(a);
        // today is worked and tomorrow is marked absent, so both the estimate and the earned-so-far figure are read
        put(a, a.today(), 0, 0);
        Calendar tmr = (Calendar) a.today().clone();
        tmr.add(Calendar.DAY_OF_MONTH, 1);
        put(a, tmr, 0, ShiftStore.ST_ABSENT);
        double[] e = new Extras(a).earn(new Extras(a).stats());
        assertEquals("one worked shift at 400", 400.0, e[0], 0.01);
        assertEquals("and that is what he has earned so far", 400.0, e[1], 0.01);
    }

    /** The night and the X are priced at their own hours: two of the absent kind would have been 1600 more. */
    @Test public void anAbsentNightIsNotPaidEither() {
        MainActivity a = app();
        put(a, day(a, 2), 1, ShiftStore.ST_ABSENT);
        put(a, day(a, 3), 2, ShiftStore.ST_ABSENT);
        double[] e = new Extras(a).earn(new Extras(a).stats());
        assertEquals("nothing is priced for two absent shifts", 0.0, e[0], 0.01);
    }

    /** The roster still counts them: the fix takes the money out, not the shift. */
    @Test public void theAbsentShiftStillCountsOnTheRoster() {
        MainActivity a = app();
        put(a, day(a, 4), 0, ShiftStore.ST_ABSENT);
        Extras.St s = new Extras(a).stats();
        assertEquals("the shift is still scheduled", 1, s.shifts);
        assertEquals("and it is still recorded as absent", 1, s.absent);
    }
}
