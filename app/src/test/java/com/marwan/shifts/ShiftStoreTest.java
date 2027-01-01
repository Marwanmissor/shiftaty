package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class ShiftStoreTest {
    static List<int[]> l(int[]... xs) { return new ArrayList<>(Arrays.asList(xs)); }
    static boolean[] act(String csv) { return ShiftStore.activeOf(csv); }

    @Test public void parseDropsInactiveHospitalsButKeepsOff() {
        List<int[]> r = ShiftStore.parse("00,13,41", act("0"));   // day@0, night@1 (inactive), leave
        assertEquals(2, r.size());
        assertArrayEquals(new int[]{0, 0, 0, -1}, r.get(0));
        // the leave type is gone in 4.4.2: the day reads as off and keeps the leave mark
        assertArrayEquals(new int[]{3, 1, ShiftStore.ST_LEAVE, -1}, r.get(1));
    }

    @Test public void parseReadsStatusAndClampsBadStatus() {
        // old one-digit status: 3 used to mean deducted and now maps to its bit (4)
        List<int[]> r = ShiftStore.parse("003,019", act("0,1"));
        assertArrayEquals(new int[]{0, 0, ShiftStore.ST_DEDUCT, -1}, r.get(0));
        assertArrayEquals(new int[]{0, 1, 0, -1}, r.get(1));   // old status 9 is invalid -> 0
        // new two-digit mask: 17 = arrived early + leave is read as written
        List<int[]> n = ShiftStore.parse("0017,0032", act("0"));
        assertArrayEquals(new int[]{0, 0, 17, -1}, n.get(0));
        assertArrayEquals(new int[]{0, 0, ShiftStore.ST_ABSENT, -1}, n.get(1));
    }

    @Test public void statusTogglesAndDroppedLeftFine() {
        int st = ShiftStore.toggle(0, ShiftStore.ST_EARLY);
        assertEquals(ShiftStore.ST_EARLY, st);
        assertEquals(0, ShiftStore.toggle(st, ShiftStore.ST_EARLY));      // the same mark again clears it
        // a standing mark replaces everything else
        assertEquals(ShiftStore.ST_LATE, ShiftStore.toggle(ShiftStore.ST_EARLY, ShiftStore.ST_LATE));
        assertEquals(ShiftStore.ST_LEAVE, ShiftStore.toggle(ShiftStore.ST_EARLY, ShiftStore.ST_LEAVE));
        assertEquals(ShiftStore.ST_ABSENT, ShiftStore.toggle(ShiftStore.ST_LEAVE, ShiftStore.ST_ABSENT));
        assertEquals(ShiftStore.ST_EARLY, ShiftStore.toggle(ShiftStore.ST_LATE, ShiftStore.ST_EARLY));
        // the dropped "left fine" bit is masked on read, so old data is a plain attended shift
        assertEquals(0, ShiftStore.parse("0008", act("0")).get(0)[2]);
        assertEquals(ShiftStore.ST_EARLY, ShiftStore.parse("0009", act("0")).get(0)[2]);
        assertEquals(0, ShiftStore.parse("004", act("0")).get(0)[2]);      // old one-digit 4 = left fine
        assertEquals(5, ShiftStore.ST_BIT.length);
    }

    @Test public void acEndsAtEightNextMorning() {
        assertEquals(32, ShiftStore.END[8]);
        assertTrue(ShiftStore.nightType(8));
        assertTrue(ShiftStore.nightType(9));
        assertTrue(ShiftStore.nightType(1));
        assertTrue(ShiftStore.nightType(2));
        assertFalse(ShiftStore.nightType(0));
        assertFalse(ShiftStore.nightType(6));
        assertFalse(ShiftStore.nightType(3));
    }

    @Test public void restCalculationsKeepMinutePrecisionForEditedShiftTimes() {
        try {
            ShiftTimes.reset();
            // yesterday's night ends 08:30, today's day starts 19:29: 10 h 59 min of rest, below the 11 h rule
            ShiftTimes.START[1] = 20 * 60 + 30;
            ShiftTimes.START[0] = 19 * 60 + 29;
            ShiftTimes.syncStore();
            assertEquals(10, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{1, 0, 0}), l(new int[]{0, 0, 0})), 60));
            // two shifts that overlap by 15 minutes even though their hours are 8 and 20
            ShiftTimes.START[0] = 8 * 60 + 30;
            ShiftTimes.START[1] = 20 * 60 + 15;
            ShiftTimes.syncStore();
            assertEquals(0, Math.floorDiv(ShiftStore.sameDayRestMin(l(new int[]{0, 0, 0}, new int[]{1, 0, 0})), 60));
        } finally {
            ShiftTimes.reset();
        }
    }

    @Test public void restGap() {
        // AC (ends 8am) then B (starts 2pm): 6h rest. The old KIND_HOURS based end (26) gave 12 and missed it.
        assertEquals(6, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{8, 0, 0}), l(new int[]{6, 0, 0})), 60));
        assertEquals(0, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{1, 0, 0}), l(new int[]{0, 0, 0})), 60));   // night then day
        assertEquals(12, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{0, 0, 0}), l(new int[]{0, 0, 0})), 60));  // day then day
        assertEquals(12, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{1, 0, 0}), l(new int[]{1, 0, 0})), 60));  // night then night
        assertEquals(-1, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{3, 0, 0}), l(new int[]{0, 0, 0})), 60));  // yesterday off
        assertEquals(-1, Math.floorDiv(ShiftStore.restGapMin(Collections.<int[]>emptyList(), l(new int[]{0, 0, 0})), 60));
    }
}
