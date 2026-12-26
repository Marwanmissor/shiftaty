package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * The question the render raised: can the hero read "3 of 0"? This writes three worked day shifts inside the current
 * period and asks the same Attendance the hero asks.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class HeroDenominatorProbeTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }


    @Test public void threeWorkedShiftsAreThreeOfThree() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 3; i++) {
            String k = a.key(d);
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, 0);
            a.saveShifts(k, l);
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        Attendance at = Attendance.of(a, g, 0);
        System.out.println("PROBE roster=" + at.roster + " attended=" + at.attended + " today=" + a.key(a.today()) + " periodStart=" + a.key(a.periodStart()));
        assertEquals("three rostered", 3.0, at.roster, 0.0001);
        assertEquals("three attended", 3.0, at.attended, 0.0001);
    }
}
