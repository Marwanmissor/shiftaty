package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A night that runs past midnight belongs to the day it started on, once. His case: 20:00 on the 9th, ending 08:00
 * on the 10th, is one shift on the 9th and nothing at all on the 10th.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class OvernightTest {

    private MainActivity a;

    @Before public void fresh() {
        // the file as well as the connection: reset() keeps it, so a day another class wrote in the same JVM was still
        // here and these cases counted two shifts where they wrote one
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        // no test may reach the network, and this class did not say so: a save kicks a sync, and a runner that can
        // reach a server could write a second night into the same period between the two assertions below - which is
        // how this case counted a twelve-hour night twice on CI and never here
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        // the finished month, the way ScenarioTest does it: every day of it is behind him, so a fixture placed at the
        // start of the period is never ahead of the clock. On the 1st the current period had no day behind it at all,
        // and the two cases here went red on the first nine days of every month (month-start sweep, 26 December).
        a.periodOffset = -1;
    }

    /** The night this class writes is not the next class's to read: the shared settle drains and wipes. */
    @org.junit.After public void real() { TestWait.wipe(); Sync.OFF = false; }

    private String day(int offset) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, offset);
        return a.key(c);
    }

    @Test public void aNightPastMidnightIsOneShiftOnTheDayItStarted() {
        String k9 = day(8), k10 = day(9);
        List<int[]> l = a.shiftsOn(k9);
        a.putShift(k9, l, 1, 0);   // night, 20:00 to 08:00
        a.saveShifts(k9, l);

        assertEquals("one shift on the day it started", 1, a.shiftsOn(k9).size());
        assertTrue("and nothing at all on the next day", a.shiftsOn(k10).isEmpty());

        Attendance at = Attendance.of(a, PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today()), 0);
        assertEquals("a twelve-hour night is one shift of twelve, counted once", 1.0, at.roster, 0.0001);
        assertEquals(1.0, at.attended, 0.0001);
    }

    @Test public void theNextDayIsNeverGivenASecondShiftOfItsOwn() {
        // a night that began yesterday evening is still running this morning: it is shown on today, and it is
        // counted once, on the day it started
        // the last night of the finished period and the day it runs into: both behind the clock, whatever the date
        Calendar y = a.periodEnd();
        y.add(Calendar.DAY_OF_MONTH, -1);
        Calendar into = a.periodEnd();
        String ky = a.key(y), kt = a.key(into);
        List<int[]> l = a.shiftsOn(ky);
        a.putShift(ky, l, 1, 0);
        a.saveShifts(ky, l);
        // the night is carried onto today only while it is still running: nothing is invented on a day it never
        // reached. Which of the two this run sees depends on the hour the test is run at, so the hour decides the
        // expectation instead of the test assuming it is after eight in the morning.
        // the end of the night is the app's own end for that shift on that day, not a minute count read off a table:
        // END_MIN[1] is the length of the night, so comparing it with the minute of the day said the shift was still
        // running until noon, and this test failed every morning between eight and twelve
        TodayScreen ts = new TodayScreen(a);
        long endMs = ts.endAt(y, new int[]{1, 0, 0, -1});
        boolean stillRunning = System.currentTimeMillis() < endMs;
        int[] carried = ts.carriedOver(into);
        if (stillRunning) assertTrue("a night still running is carried onto today", carried != null);
        else assertTrue("an ended night is not carried onto today", carried == null);
        assertTrue("today's own roster holds nothing of it", a.shiftsOn(kt).isEmpty());
        assertEquals("and it is one shift, not two", 1.0,
                Attendance.of(a, PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today()), 0).roster, 0.0001);
    }
}
