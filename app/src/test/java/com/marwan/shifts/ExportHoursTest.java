package com.marwan.shifts;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * What one saved shift counts in the PDF / PNG / shared text. A shift marked إجازة counts the hours of the shift
 * it replaced, so an X taken as leave counts 24 and an AC counts 18; a leave day with no shift counts one shift
 * at the hospital it names, which is that hospital's unit. The rule used to be a flat twelve for both, and that
 * flat twelve is what made the exported attended total disagree with the roster.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ExportHoursTest {

    @Test public void aLeaveShiftCountsTheShiftItReplaced() {
        assertEquals("a day shift", 12, ExportLayer.hoursOf(new int[]{0, 0, ShiftStore.ST_LEAVE}, 12));
        assertEquals("X is 24 hours", 24, ExportLayer.hoursOf(new int[]{2, 0, ShiftStore.ST_LEAVE}, 12));
        assertEquals("AC is 18 hours", 18, ExportLayer.hoursOf(new int[]{8, 0, ShiftStore.ST_LEAVE}, 12));
        assertEquals("A is 6 hours", 6, ExportLayer.hoursOf(new int[]{5, 0, ShiftStore.ST_LEAVE}, 12));
    }

    /** A leave day has no shift to replace, so it is worth one shift at the hospital it names. */
    @Test public void aLeaveDayIsOneShiftAtItsHospital() {
        assertEquals(12, ExportLayer.hoursOf(new int[]{3, 0, ShiftStore.ST_LEAVE}, 12));
        assertEquals(18, ExportLayer.hoursOf(new int[]{3, 0, ShiftStore.ST_LEAVE}, 18));
        assertEquals(24, ExportLayer.hoursOf(new int[]{3, 0, ShiftStore.ST_LEAVE}, 24));
        assertEquals("the retired leave kind reads the same way", 18, ExportLayer.hoursOf(new int[]{4, 0, 0}, 18));
        assertEquals(0, ExportLayer.hoursOf(new int[]{3, 0, 0}, 12));
    }

    @Test public void ordinaryShiftsKeepTheirOwnHours() {
        assertEquals(12, ExportLayer.hoursOf(new int[]{0, 0, 0}, 18));
        assertEquals(24, ExportLayer.hoursOf(new int[]{2, 0, 0}, 18));
        assertEquals(18, ExportLayer.hoursOf(new int[]{8, 0, 0}, 12));
        assertEquals(6, ExportLayer.hoursOf(new int[]{5, 0, 0}, 18));
        assertEquals(0, ExportLayer.hoursOf(new int[]{3, 0, 0}, 12));
        assertEquals("absent keeps its planned hours", 12, ExportLayer.hoursOf(new int[]{0, 0, ShiftStore.ST_ABSENT}, 18));
        assertEquals(24, ExportLayer.hoursOf(new int[]{2, 0, ShiftStore.ST_ABSENT}, 12));
        assertEquals(12, ExportLayer.hoursOf(new int[]{0, 0, ShiftStore.ST_EARLY | ShiftStore.ST_LATE}, 12));
    }

    /** The worked total drops an absence and keeps a leave, and it uses the same hours on both sides. */
    @Test public void theWorkedTotalUsesTheSameHours() {
        assertEquals(0, ExportLayer.workedHoursOf(new int[]{1, 0, ShiftStore.ST_ABSENT}, 12));
        assertEquals(18, ExportLayer.workedHoursOf(new int[]{8, 0, ShiftStore.ST_LEAVE}, 12));
        assertEquals(6, ExportLayer.workedHoursOf(new int[]{5, 0, 0}, 18));
    }
}
