package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;

/**
 * DeepSeek's finding: the copy-last-month walk cloned a midnight period start and compared against a midnight end, so
 * on the night the clocks change the walk lands at 01:00 and the last day of the month falls out of it, in both the
 * source and the destination walk. The walks run at noon now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CopyPrevLastDayTest {

    @Test public void aHospitalRosteredOnlyOnTheLastDayIsStillOffered() {
        MainActivity a = AbsentPayTest.app();
        a.sp.edit().putString("hids", "0,1").putString("h0", "صيدناوي").putString("h1", "الجوي").commit();
        a.hidsC = null;
        // the last day of the previous period, and only there, holds a shift at hospital 1
        Calendar lastDay = (Calendar) a.periodStart().clone();
        lastDay.add(Calendar.DAY_OF_MONTH, -1);
        a.saveShifts(MainActivity.key(lastDay), new ArrayList<>(java.util.Arrays.asList(new int[][]{{0, 1, 0, 0}})), false);
        assertTrue("the hospital rostered only on the last day is offered",
                new CopyPrev(a).hospitalsInPrev().contains(1));
    }
}
