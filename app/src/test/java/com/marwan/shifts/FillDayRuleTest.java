package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One rule for filling a day at one hospital (reviewer H4).
 *
 * Copying a D onto a day holding an N at the same hospital kept both, so the day counted two shifts. A pattern kept
 * an Off day beside the new shift whenever the hospital's id was not 0, and it dropped a shift he had already
 * answered when its kind differed. A hospital holds one shift a day, and an answered shift is a record.
 */
public class FillDayRuleTest {

    static List<int[]> day(int[]... shifts) { return new ArrayList<>(Arrays.asList(shifts)); }

    @Test public void theNewShiftReplacesTheOldOneAtThatHospital() {
        List<int[]> out = Extras.fillDay(day(new int[]{1, 0, 0, -1}), 0, 0);
        assertEquals("one shift at that hospital, not two", 1, out.size());
        assertEquals("and it is the one being written", 0, out.get(0)[0]);
    }

    @Test public void anotherHospitalsShiftStays() {
        List<int[]> out = Extras.fillDay(day(new int[]{1, 1, 0, -1}), 0, 0);
        assertEquals("the other hospital keeps its shift", 2, out.size());
        boolean kept = false;
        for (int[] x : out) if (x[1] == 1 && x[0] == 1) kept = true;
        assertTrue(kept);
    }

    @Test public void anAnsweredShiftIsARecordAndIsNotOverwritten() {
        List<int[]> out = Extras.fillDay(day(new int[]{1, 0, ShiftStore.ST_ABSENT, -1}), 0, 0);
        assertEquals("the answered shift stays alone", 1, out.size());
        assertEquals("with its answer", ShiftStore.ST_ABSENT, out.get(0)[2]);
    }

    @Test public void anOffDayBesideTheNewShiftIsGone() {
        // the pattern used to keep the Off whenever the hospital's id was not 0
        List<int[]> out = Extras.fillDay(day(new int[]{3, 0, 0, -1}), 0, 2);
        assertEquals("the day holds the shift it was given", 1, out.size());
        assertEquals("and no Off beside it", 0, out.get(0)[0]);
    }

    /**
     * A rest day over a day holding an answer keeps the answer. A rest day is the day's own state and clears every
     * hospital on it, but an answered shift is a record and not a plan - the same line this class states for a shift
     * written at a hospital. A copy, a wish or a quick entry used to delete the attendance with the rest.
     */
    @Test public void aRestDayDoesNotWipeAnAnsweredShift() {
        List<int[]> out = Extras.fillDay(day(new int[]{1, 1, ShiftStore.ST_ABSENT, -1}), 3, 0);
        assertEquals("the answered shift stays alone", 1, out.size());
        assertEquals("at its own hospital", 1, out.get(0)[1]);
        assertEquals("with its answer", ShiftStore.ST_ABSENT, out.get(0)[2]);
    }

    /** A rest day beside an answered shift, the other way round: the answer at hospital 0 too. */
    @Test public void aRestDayDoesNotWipeAnAnsweredShiftAtTheRestDayRecord() {
        List<int[]> out = Extras.fillDay(day(new int[]{0, 0, ShiftStore.ST_EARLY, -1}), 3, 0);
        assertEquals("the attended shift stays alone", 1, out.size());
        assertEquals("with its attendance", ShiftStore.ST_EARLY, out.get(0)[2]);
    }

    @Test public void aRestDayIsTheWholeDay() {
        List<int[]> out = Extras.fillDay(day(new int[]{0, 1, 0, -1}, new int[]{1, 0, 0, -1}), 3, 0);
        assertEquals("a rest day leaves one entry", 1, out.size());
        assertTrue("and it is the rest", ShiftStore.off(out.get(0)[0]));
    }
}
