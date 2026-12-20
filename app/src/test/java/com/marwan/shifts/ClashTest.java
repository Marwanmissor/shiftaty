package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Two shifts on one date can overlap in real time: D runs 08:00 to 20:00 and X runs 08:00 to 08:00 the next morning,
 * so a roster that asks for both asks for the impossible. The clash check compared yesterday's night against today
 * and never looked inside the day itself, so that pair went unflagged. Synthetic data only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ClashTest {

    static MainActivity one() {
        MainActivity a = Beta1CountingTest.install("0");
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(java.util.Calendar.DAY_OF_MONTH, 1); }
        return a;
    }

    static void day(MainActivity a, String key, int[]... shifts) {
        a.db().putRaw("d_" + key, ShiftStore.encode(Arrays.asList(shifts)));
    }

    @Test public void twoOverlappingShiftsOnOneDayClash() {
        MainActivity a = one();
        String k = a.key(a.periodStart());
        day(a, k, new int[]{0, 0, 0, 0}, new int[]{2, 0, 0, 0});
        assertTrue("a day shift and a 24-hour shift cannot both be worked", a.clashOn(k));
    }

    @Test public void aMorningAndANightOnOneDayDoNotClash() {
        MainActivity a = one();
        String k = a.key(a.periodStart());
        day(a, k, new int[]{5, 0, 0, 0}, new int[]{1, 0, 0, 0});
        assertFalse("a morning and a night leave a gap", a.clashOn(k));
    }

    @Test public void aShiftMarkedLeaveTakesNoTime() {
        MainActivity a = one();
        String k = a.key(a.periodStart());
        day(a, k, new int[]{0, 0, 0, 0}, new int[]{2, 0, ShiftStore.ST_LEAVE});
        assertFalse("leave occupies no time, so it cannot clash", a.clashOn(k));
    }
}
