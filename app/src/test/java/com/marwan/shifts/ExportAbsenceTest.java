package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * An absence is not worked hours. It stays in the plan because it was scheduled, but the export counted it at the
 * full length of its shift, so the picture disagreed with every other screen about the same month.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class ExportAbsenceTest {

    @Test public void anAbsenceAddsNoWorkedHours() {
        int[] absent = new int[]{0, 1, ShiftStore.ST_ABSENT};     // a day shift, marked غياب
        assertEquals("planned hours keep the shift", MainActivity.KIND_HOURS[0], ExportLayer.hoursOf(absent));
        assertEquals("worked hours are none", 0, ExportLayer.workedHoursOf(absent));
    }

    @Test public void aShiftHeAttendedStillCounts() {
        int[] worked = new int[]{1, 1, 0};
        assertEquals(MainActivity.KIND_HOURS[1], ExportLayer.workedHoursOf(worked));
    }

    @Test public void leaveIsUnchanged() {
        int[] leave = new int[]{0, 1, ShiftStore.ST_LEAVE};
        assertEquals("a leave day counts its leave hours", ExportLayer.LEAVE_H, ExportLayer.hoursOf(leave));
        assertEquals("and it is not absence", ExportLayer.LEAVE_H, ExportLayer.workedHoursOf(leave));
    }
}
