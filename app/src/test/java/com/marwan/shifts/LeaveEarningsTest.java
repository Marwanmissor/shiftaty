package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

/**
 * A shift taken as leave is on the roster and on the target, and nobody worked it. The estimate used to price it
 * with the rest: its hours went into the record's own hours and only the absences came back out.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeaveEarningsTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }


    /** One shift worked and one taken as leave, at 400 a shift of twelve hours. */
    @Test public void aShiftTakenAsLeaveIsNotPaid() {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        AbsentPayTest.put(a, a.today(), 0, 0);
        Calendar leave = (Calendar) a.today().clone();
        leave.add(Calendar.DAY_OF_MONTH, 1);
        AbsentPayTest.put(a, leave, 0, ShiftStore.ST_LEAVE);
        Extras ex = new Extras(a);
        Extras.St s = ex.stats();
        assertEquals("both shifts are on the roster", 24.0, s.hh[0], 0.0001);
        assertEquals("one of them is earnable", 12.0, ex.earnableAt(s, 0), 0.0001);
        assertEquals("one shift at 400", 400.0, ex.earn(s)[0], 0.01);
    }
}
