package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Rest between two shifts of the same day ignores the shifts he did not work (reviewer item 5).
 *
 * A leave and an absence were counted as work here, so a day holding a leave and one real shift measured a gap
 * between the shift and a shift that never happened and warned about short rest. restGapMin already skipped them.
 */
public class SameDayRestTest {

    private static List<int[]> day(int[]... rows) {
        List<int[]> l = new ArrayList<int[]>();
        for (int[] r : rows) l.add(r);
        return l;
    }

    @Test public void aLeaveBesideAShiftIsNoRestWarning() {
        // one real shift, and a leave on the same day: there is nothing to measure between
        assertEquals(-1, ShiftStore.sameDayRestMin(day(new int[]{0, 0}, new int[]{0, 1, ShiftStore.ST_LEAVE, -1})));
    }

    @Test public void anAbsenceBesideAShiftIsNoRestWarning() {
        assertEquals(-1, ShiftStore.sameDayRestMin(day(new int[]{0, 0}, new int[]{0, 1, ShiftStore.ST_ABSENT})));
    }

    @Test public void twoRealShiftsStillMeasureTheirGap() {
        // the day shift ends at 20:00 and the night starts at 20:00: no rest between them
        assertEquals(0, ShiftStore.sameDayRestMin(day(new int[]{0, 0}, new int[]{1, 1})));
    }
}
