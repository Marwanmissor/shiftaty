package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * A shift that has not started yet is not counted (his decision, 23 Dec).
 *
 * Today's evening shift used to join the weekly bars and the streak from midnight, while the rings and the attendance
 * figure waited for it to begin: one screen said he had worked a shift he had not started. Both now read the same
 * rule, dayBegun, so a shift still ahead of him counts nowhere as work until the clock reaches it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpcomingShiftNotCountedTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }


    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH); RosterDb.reset(); }

    private MainActivity oneHospital() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        android.content.SharedPreferences.Editor e = a.sp.edit();
        e.putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putInt("roster", 1);
        DataLayer.setRosters(e, 0, java.util.Arrays.asList(1));
        e.commit();
        a.hidsC = null;
        return a;
    }

    /** The day the app calls today, with one shift of the given kind on it. */
    private void todayWith(MainActivity a, int kind) {
        String k = a.key(a.today());
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{kind, 0});
        a.db().putRaw("d_" + k, ShiftStore.encode(l));
        a.render();
    }

    /** A clock reading on today's date at the given hour and minute. */
    private static long at(MainActivity a, int hour, int min) {
        Calendar c = (Calendar) a.today().clone();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, min);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static double weekCount(MainActivity a, long now) {
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today(), false, now);
        double n = 0;
        for (double[] week : g.wkPast) for (double v : week) n += v;
        return n;
    }

    @Test public void todaysEveningShiftIsNotInTheWeeklyBarsBeforeItBegins() {
        MainActivity a = oneHospital();
        todayWith(a, 1);   // the night shift, which starts at 20:00
        assertEquals("before it starts, the bars have nothing of today's shift", 0.0,
                weekCount(a, at(a, 19, 0)), 0.0001);
        assertEquals("once it starts, it is there", 1.0, weekCount(a, at(a, 20, 30)), 0.0001);
    }

    @Test public void aShiftOfAnEarlierDayCountsWhateverTheClockSays() {
        MainActivity a = oneHospital();
        // yesterday's night shift is begun by definition
        Calendar y = (Calendar) a.today().clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{1, 0});
        a.db().putRaw("d_" + a.key(y), ShiftStore.encode(l));
        a.render();
        assertEquals("an earlier day is work he has done", 1.0, weekCount(a, at(a, 0, 5)), 0.0001);
    }

    @Test public void theRuleItself() {
        MainActivity a = oneHospital();
        Calendar todayNoon = DataLayer.dayCursor(a.today());
        Calendar yesterday = (Calendar) todayNoon.clone();
        yesterday.add(Calendar.DAY_OF_MONTH, -1);
        Calendar tomorrow = (Calendar) todayNoon.clone();
        tomorrow.add(Calendar.DAY_OF_MONTH, 1);
        assertTrue("an earlier day has begun", PeriodAgg.dayBegun(yesterday, 1, todayNoon, at(a, 0, 1)));
        assertFalse("a day still ahead has not", PeriodAgg.dayBegun(tomorrow, 1, todayNoon, at(a, 23, 59)));
        assertFalse("today's night shift, before 20:00", PeriodAgg.dayBegun(todayNoon, 1, todayNoon, at(a, 19, 59)));
        assertTrue("today's night shift, after 20:00", PeriodAgg.dayBegun(todayNoon, 1, todayNoon, at(a, 20, 0)));
        assertTrue("today's day shift has begun by 9am", PeriodAgg.dayBegun(todayNoon, 0, todayNoon, at(a, 9, 0)));
    }

    /**
     * A day counts for the streak only when a work shift of it has begun. An Off entry sits on the same day as the
     * shift and starts at midnight, so it used to set the day begun before it was skipped, and a leave day or an
     * evening shift he had not started held the streak open.
     */
    @Test public void anOffOrLeaveEntryDoesNotMakeTheDayWorked() {
        MainActivity a = oneHospital();
        Calendar todayNoon = DataLayer.dayCursor(a.today());
        List<int[]> offPlusNight = new ArrayList<int[]>();
        offPlusNight.add(new int[]{3, 0});
        offPlusNight.add(new int[]{1, 0});
        assertFalse("an Off entry on the day does not begin it for him", Extras.workedDay(offPlusNight, todayNoon, todayNoon, at(a, 19, 0)));
        assertTrue("his night shift does, once 20:00 has come", Extras.workedDay(offPlusNight, todayNoon, todayNoon, at(a, 20, 30)));

        List<int[]> leave = new ArrayList<int[]>();
        leave.add(new int[]{3, 0, ShiftStore.ST_LEAVE, -1});
        assertFalse("a leave day is not a day he worked", Extras.workedDay(leave, todayNoon, todayNoon, at(a, 23, 0)));

        List<int[]> absent = new ArrayList<int[]>();
        absent.add(new int[]{0, 0, ShiftStore.ST_ABSENT});
        assertFalse("and neither is an absence", Extras.workedDay(absent, todayNoon, todayNoon, at(a, 23, 0)));
    }
}
