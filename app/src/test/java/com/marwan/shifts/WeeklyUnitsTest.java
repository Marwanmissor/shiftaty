package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The weekly bars are in the record's own units, not one per shift entry (his decision, 23 Dec).
 *
 * The counter added one per entry, so a six-hour X and a twelve-hour A both came out as 1 and the chart was not in
 * units at all. It now adds each begun shift's units to its own hospital or track, and the chart draws one record at
 * a time: a hospital and its track count apart, so their units are never added into one number.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WeeklyUnitsTest {
    /**
     * One still date. Both checks count the shifts that have begun in this period, and they seed the period's first
     * two days: on the 1st of a month whose period starts on the 1st, those days are today and tomorrow, nothing has
     * begun, and the count came out 0. Green on 31 December, red on 1 January, with nothing changed in the app.
     */
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }
    @org.junit.After public void realClockAgain() { TestClock.real(); }

    @Before public void fresh() { RosterDb.reset(); }

    private MainActivity oneHospital() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        return a;
    }

    /** Two days already behind him: a twelve-hour day shift and a six-hour X. */
    private void twoKindsOfShift(MainActivity a) {
        Calendar d = (Calendar) a.periodStart().clone();
        a.saveShifts(a.key(d), list(new int[]{0, 0}));       // A: 12 hours = one unit at a 12-hour hospital
        d.add(Calendar.DAY_OF_MONTH, 1);
        a.saveShifts(a.key(d), list(new int[]{5, 0}));       // X: 6 hours = half a unit
    }

    private static List<int[]> list(int[]... rows) {
        List<int[]> l = new ArrayList<int[]>();
        for (int[] r : rows) l.add(r);
        return l;
    }

    private static double weekTotal(PeriodAgg g, int h) {
        double n = 0;
        for (double[] week : g.wkPast) n += week[h];
        return n;
    }

    @Test public void aSixHourShiftIsHalfAUnitNotOne() {
        MainActivity a = oneHospital();
        twoKindsOfShift(a);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("12 hours plus 6 hours is 1.5 units at a 12-hour hospital, not two shifts",
                1.5, weekTotal(g, 0), 0.0001);
    }

    @Test public void twoRecordsAreNeverAddedTogether() {
        MainActivity a = oneHospital();
        int t = a.addTrack(0);
        a.sp.edit().putInt("htu_" + t, 12).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        a.saveShifts(a.key(d), list(new int[]{0, 0}));
        d.add(Calendar.DAY_OF_MONTH, 1);
        a.saveShifts(a.key(d), list(new int[]{0, t}));
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("the hospital's week holds its own shift", 1.0, weekTotal(g, 0), 0.0001);
        assertEquals("and the track's week its own", 1.0, weekTotal(g, t), 0.0001);
    }
}
