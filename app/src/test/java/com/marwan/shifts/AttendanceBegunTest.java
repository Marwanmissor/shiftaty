package com.marwan.shifts;

import android.app.Activity;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A shift counts as attended once it has begun, not once its day has come (his rule, 22 Dec: «شيفت لسه مبداش يتحسب
 * حضرت ازاي يعني ده منطق؟»). Today's evening shift used to sit in the attended figure all morning, and in the hours
 * done with it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AttendanceBegunTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }


    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private void paint(Calendar day, int kind) {
        String k = a.key(day);
        java.util.List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, 0);
        a.saveShifts(k, l);
    }

    /** The instant this kind of shift begins on that day. */
    private static long startOf(Calendar day, int kind) {
        Calendar s = (Calendar) day.clone();
        s.set(Calendar.HOUR_OF_DAY, ShiftStore.START_MIN[kind] / 60);
        s.set(Calendar.MINUTE, ShiftStore.START_MIN[kind] % 60);
        s.set(Calendar.SECOND, 0);
        s.set(Calendar.MILLISECOND, 0);
        return s.getTimeInMillis();
    }

    private PeriodAgg at(long now) {
        return PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today(), false, now);
    }

    @Test public void aShiftLaterTodayIsNotAttendedYet() {
        Calendar today = a.today();
        paint(today, 1);
        PeriodAgg g = at(startOf(today, 1) - 3600000L);
        assertEquals("a shift that has not started is not attended", 0, g.workedPast);
        assertEquals("and its units are not attended either", 0.0, g.huPast[0], 0.0001);
        assertEquals("nor are its hours done", 0.0, g.done, 0.0001);
        assertEquals("while the roster it belongs to still counts it", 1, g.cnt);
        Attendance at = Attendance.of(a, g, 0);
        assertEquals("so the attendance figure does not move before it starts", 0, at.percent());
    }

    @Test public void theSameShiftIsAttendedOnceItBegins() {
        Calendar today = a.today();
        paint(today, 1);
        PeriodAgg g = at(startOf(today, 1) + 60000L);
        assertEquals("a minute after it begins it counts", 1, g.workedPast);
        assertTrue("with its units", g.huPast[0] > 0);
        assertTrue("and its hours", g.done > 0);
    }

    @Test public void anEarlierDayIsAttendedWhateverTheClockSays() {
        Calendar yesterday = (Calendar) a.today().clone();
        yesterday.add(Calendar.DAY_OF_MONTH, -1);
        paint(yesterday, 1);
        PeriodAgg g = at(startOf(a.today(), 0) - 6 * 3600000L);
        assertEquals("a shift on a day that has gone is attended", 1, g.workedPast);
        assertTrue("with its units", g.huPast[0] > 0);
    }
}
