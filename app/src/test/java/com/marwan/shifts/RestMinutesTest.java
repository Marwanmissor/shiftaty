package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.After;
import org.junit.Test;

/**
 * The rest gap and the same-day gap are measured with the real clock times, minutes included.
 * 4.3.1 kept only the hour of each start, so a shift set to 07:30 was measured as 08:00.
 */
public class RestMinutesTest {
    static List<int[]> l(int[]... xs) { return new ArrayList<>(Arrays.asList(xs)); }
    static final int DAY = 0, NIGHT = 1, X = 2, A = 5, B = 6, C = 7, AC = 8, BC = 9;

    @After public void back() { ShiftTimes.reset(); }

    @Test public void halfPastSevenIsNotEight() {
        ShiftTimes.START[DAY] = 7 * 60 + 30;
        ShiftTimes.syncStore();
        assertEquals(7 * 60 + 30, ShiftStore.START_MIN[DAY]);
        assertEquals(19 * 60 + 30, ShiftStore.END_MIN[DAY]);          // 12 hours later
        // after B (ends 20:00) the rest before a 07:30 start is 11 h 30, not 12 h
        assertEquals(690, ShiftStore.restGapMin(l(new int[]{B, 0, 0}), l(new int[]{DAY, 0, 0})));
        assertEquals(11, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{B, 0, 0}), l(new int[]{DAY, 0, 0})), 60));
        // after the night (ends 08:00 the next morning) a 07:30 start overlaps it: zero rest, never negative
        assertEquals(0, ShiftStore.restGapMin(l(new int[]{NIGHT, 0, 0}), l(new int[]{DAY, 0, 0})));
    }

    @Test public void shortRestAcrossMidnightIsCaught() {
        // night starting 20:15 runs to 08:15; a day shift at 08:00 the next morning leaves no rest at all,
        // where the hour tables said 0 as well but for the wrong reason: they read 20:00 and 08:00.
        ShiftTimes.START[NIGHT] = 20 * 60 + 15;
        ShiftTimes.syncStore();
        assertEquals(20 * 60 + 15, ShiftStore.START_MIN[NIGHT]);
        assertEquals(32 * 60 + 15, ShiftStore.END_MIN[NIGHT]);
        assertEquals(0, ShiftStore.restGapMin(l(new int[]{NIGHT, 0, 0}), l(new int[]{DAY, 0, 0})));
        // and a day shift at 09:00 leaves 45 minutes, not the 60 the hour tables claimed
        ShiftTimes.START[DAY] = 9 * 60;
        ShiftTimes.syncStore();
        assertEquals(45, ShiftStore.restGapMin(l(new int[]{NIGHT, 0, 0}), l(new int[]{DAY, 0, 0})));
        assertEquals(0, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{NIGHT, 0, 0}), l(new int[]{DAY, 0, 0})), 60));
    }

    @Test public void longShiftsKeepTheirMinutesPastMidnight() {
        ShiftTimes.START[NIGHT] = 20 * 60 + 30;
        ShiftTimes.syncStore();
        assertEquals(8 * 60, ShiftStore.START_MIN[X]);                 // X keeps its own 08:00
        assertEquals(32 * 60, ShiftStore.END_MIN[X]);                  // and ends 08:00 the next morning
        assertEquals(32 * 60 + 30, ShiftStore.END_MIN[AC]);            // AC ends where the night ends
        assertEquals(32 * 60 + 30, ShiftStore.END_MIN[BC]);
    }

    @Test public void sameDayGapUsesMinutesToo() {
        ShiftTimes.START[DAY] = 7 * 60 + 30;
        ShiftTimes.syncStore();
        // the day now runs 07:30-19:30, so it reaches into B (14:00-20:00): no gap at all
        assertEquals(0, ShiftStore.sameDayRestMin(l(new int[]{DAY, 0, 0}, new int[]{B, 0, 0})));
        // A (08:00-14:00) and B (14:00-20:00) only touch
        assertEquals(0, ShiftStore.sameDayRestMin(l(new int[]{A, 0, 0}, new int[]{B, 0, 0})));
        // C (20:00-08:00) after B (14:00-20:00) also only touches
        assertEquals(0, ShiftStore.sameDayRestMin(l(new int[]{B, 0, 0}, new int[]{C, 0, 0})));
    }

    @Test public void theShippedTimesStillGiveTheSameAnswers() {
        ShiftTimes.reset();
        assertEquals(6 * 60, ShiftStore.restGapMin(l(new int[]{AC, 0, 0}), l(new int[]{B, 0, 0})));
        assertEquals(12 * 60, ShiftStore.restGapMin(l(new int[]{DAY, 0, 0}), l(new int[]{DAY, 0, 0})));
        assertEquals(-1, ShiftStore.restGapMin(l(new int[]{3, 0, 0}), l(new int[]{DAY, 0, 0})));
        assertEquals(6, Math.floorDiv(ShiftStore.restGapMin(l(new int[]{AC, 0, 0}), l(new int[]{B, 0, 0})), 60));
    }
}
