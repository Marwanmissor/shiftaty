package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.LinkedHashMap;

/**
 * Folding two spellings of one shift keeps the marks either spelling carried.
 *
 * mergeRows and oneShiftPerHospital both wrote the later row's nap and make-up over the earlier one, so a day that
 * named the same shift twice lost its nap or its deducted leave whenever the second spelling was bare (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MergeKeepsTheMarksTest {

    static final int D = 0, N = 1, LEAVE = 3;

    @Test public void theMergeKeepsANapTheSecondSpellingDidNotName() {
        String raw = ShiftStore.encode(Arrays.asList(
                new int[]{D, 1, 0, 1},      // a day shift with the first half of a nap
                new int[]{D, 1, 0}));       // the same shift written again, bare
        LinkedHashMap<String, int[]> one = RosterDb.mergeRows(raw);
        int[] row = one.get(D + "|1");
        System.out.println("MERGE raw=[" + raw + "] nap=" + (row == null ? "?" : row[3]));
        assertEquals("the nap survives the fold", 1, row[3]);
    }

    @Test public void theMergeKeepsADeductedLeaveTheSecondSpellingDidNotName() {
        String raw = ShiftStore.encode(Arrays.asList(
                new int[]{LEAVE, 1, 0, -1, ShiftStore.LEAVE_DEDUCTED},
                new int[]{LEAVE, 1, 0}));
        LinkedHashMap<String, int[]> one = RosterDb.mergeRows(raw);
        int[] row = one.get(LEAVE + "|1");
        System.out.println("MERGE leave raw=[" + raw + "] makeUp=" + (row == null ? "?" : row[4]));
        assertEquals("the deducted leave survives the fold", 1, row[4]);
    }

    @Test public void theRestoreKeepsBothMarksWhenTwoShiftsShareAHospital() {
        // a day and a night at one hospital on one date: the restore keeps one place, and carries the marks of both
        String raw = ShiftStore.encode(Arrays.asList(
                new int[]{D, 1, 0, 1, ShiftStore.LEAVE_DEDUCTED},
                new int[]{N, 1, 0}));
        String out = RosterDb.oneShiftPerHospital(raw);
        int[] row = ShiftStore.parseAll(out).get(0);
        System.out.println("RESTORE in=[" + raw + "] out=[" + out + "] nap=" + row[3] + " flag=" + (row.length > 4 ? row[4] : -1));
        assertEquals("the nap survives", 1, row[3]);
        assertEquals("the make-up survives", ShiftStore.LEAVE_DEDUCTED, row[4]);
        assertEquals("and the later shift keeps the place", N, row[0]);
    }
}
