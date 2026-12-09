package com.marwan.shifts;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * What one saved shift counts in the PDF / PNG / shared text. A shift marked إجازة counts the 12 leave
 * hours whatever its type: 4.3.1 counted the type's hours, so a leave day on an X shift counted 24.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ExportHoursTest {

    @Test public void leaveAlwaysCountsTwelve() {
        assertEquals(UiKit.LEAVE_H, ExportLayer.hoursOf(new int[]{0, 0, ShiftStore.ST_LEAVE}));
        assertEquals(UiKit.LEAVE_H, ExportLayer.hoursOf(new int[]{2, 0, ShiftStore.ST_LEAVE}));   // X, 24h
        assertEquals(UiKit.LEAVE_H, ExportLayer.hoursOf(new int[]{8, 0, ShiftStore.ST_LEAVE}));   // AC, 18h
        assertEquals(UiKit.LEAVE_H, ExportLayer.hoursOf(new int[]{4, 0, 0}));                     // a leave day
    }

    /** A leave day is an off day that carries the leave mark now, and it still counts its 12 leave hours. */
    @Test public void aLeaveDayIsAnOffDayWithTheLeaveMark() {
        assertEquals(UiKit.LEAVE_H, ExportLayer.hoursOf(new int[]{3, 0, ShiftStore.ST_LEAVE}));
        assertEquals(0, ExportLayer.hoursOf(new int[]{3, 0, 0}));
    }

    @Test public void ordinaryShiftsKeepTheirOwnHours() {
        assertEquals(12, ExportLayer.hoursOf(new int[]{0, 0, 0}));
        assertEquals(24, ExportLayer.hoursOf(new int[]{2, 0, 0}));
        assertEquals(18, ExportLayer.hoursOf(new int[]{8, 0, 0}));
        assertEquals(0, ExportLayer.hoursOf(new int[]{3, 0, 0}));                                  // off
        assertEquals(12, ExportLayer.hoursOf(new int[]{0, 0, ShiftStore.ST_ABSENT}));               // absent keeps its planned hours
        assertEquals(24, ExportLayer.hoursOf(new int[]{2, 0, ShiftStore.ST_ABSENT}));
        assertEquals(12, ExportLayer.hoursOf(new int[]{0, 0, ShiftStore.ST_EARLY | ShiftStore.ST_LATE}));
    }
}
