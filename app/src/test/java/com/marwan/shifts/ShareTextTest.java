package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * His decision Q-1: the text he shares speaks in shifts, the way he counts them, not in hours. Before this the
 * per-hospital line printed «١٥ س / ١٧ س», which is a figure about the clock rather than about his target.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ShareTextTest {

    static MainActivity oneHospital(int unit) {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", unit).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void theSharedLineCountsShiftsNotHours() {
        MainActivity a = oneHospital(12);
        String line = a.shareLine(0, 144, TargetCount.of(17, 1));   // 144 hours at a 12-hour unit is 12 shifts
        assertTrue("the count is in shifts: " + line, line.contains(Loc.s(R.string.unit_shift_many)) || line.contains(Loc.s(R.string.unit_shift_few)) || line.contains(Loc.s(R.string.unit_shift_1)));
        assertFalse("and no hours marker is left in it: " + line, line.contains(Loc.s(R.string.s285)));
        assertTrue("what he has comes first: " + line, line.startsWith(a.duAt(144, 0)));
        assertTrue("then the target, in shifts: " + line, line.endsWith(a.shiftsCount(17)));
    }

    @Test public void aHospitalWithNoTargetPrintsOnlyWhatHeHas() {
        MainActivity a = oneHospital(24);
        String line = a.shareLine(0, 48, TargetCount.NONE);       // 48 hours at a 24-hour unit is two shifts
        assertEquals(a.duAt(48, 0), line);
        assertFalse("no separator without a target: " + line, line.contains(" / "));
    }

    @Test public void theSameHoursReadDifferentlyAtEachUnit() {
        MainActivity a = oneHospital(12);
        String at12 = a.shareLine(0, 48, TargetCount.NONE);
        a.sp.edit().putInt("htu_0", 24).commit();
        a.hidsC = null;
        String at24 = a.shareLine(0, 48, TargetCount.NONE);
        assertNotEquals("four shifts at 12 hours, two at 24", at12, at24);
    }
}
