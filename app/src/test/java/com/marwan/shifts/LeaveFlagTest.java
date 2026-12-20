package com.marwan.shifts;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The leave flag travels on the day entry itself, so it survives a save, a backup and a restore, and a day written
 * by an older build still reads as it did: no flag means the leave counts in the target, which is his default.
 */
public class LeaveFlagTest {

    @Test public void aDeductedLeaveRoundTripsThroughTheDayString() {
        String s = ShiftStore.encode(Collections.singletonList(
                new int[]{0, 0, ShiftStore.ST_LEAVE, -1, ShiftStore.LEAVE_DEDUCTED}));
        assertTrue("the flag is in the stored day: " + s, s.endsWith("x"));
        List<int[]> back = ShiftStore.parseAll(s);
        assertEquals(1, back.size());
        assertEquals("the shift is the same shift", 0, back.get(0)[0]);
        assertEquals("the leave mark is still there", ShiftStore.ST_LEAVE, back.get(0)[2]);
        assertTrue("and the flag came back with it", ShiftStore.leaveDeducted(back.get(0)));
    }

    @Test public void aDayWrittenBeforeTheFlagReadsAsCounted() {
        List<int[]> l = ShiftStore.parseAll("0a16");
        assertEquals(1, l.size());
        assertFalse("no flag means the leave counts, which is the default", ShiftStore.leaveDeducted(l.get(0)));
        assertEquals(ShiftStore.LEAVE_COUNTED, ShiftStore.leaveFlagOf(l.get(0)));
    }

    @Test public void theFlagDoesNotDisturbTheNap() {
        String s = ShiftStore.encode(Collections.singletonList(
                new int[]{1, 0, ShiftStore.ST_LEAVE, 1, ShiftStore.LEAVE_DEDUCTED}));
        List<int[]> back = ShiftStore.parseAll(s);
        assertEquals("the nap is still read", 1, ShiftStore.napOf(back.get(0)));
        assertTrue("and the flag beside it", ShiftStore.leaveDeducted(back.get(0)));
    }

    @Test public void settingTheFlagKeepsEverythingElseOnTheEntry() {
        int[] e = new int[]{1, 2, ShiftStore.ST_LEAVE, 0};
        int[] with = ShiftStore.withLeaveFlag(e, ShiftStore.LEAVE_DEDUCTED);
        assertEquals(1, with[0]);
        assertEquals(2, with[1]);
        assertEquals(ShiftStore.ST_LEAVE, with[2]);
        assertEquals("the nap is kept", 0, with[3]);
        assertTrue(ShiftStore.leaveDeducted(with));
    }
}
