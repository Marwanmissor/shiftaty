package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;

/** The times he gave, and the boundary cases around them. */
public class ShiftTimesTest {
    static final int DAY = 0, NIGHT = 1, X = 2, OFF = 3, LEAVE = 4, A = 5, B = 6, C = 7, AC = 8, BC = 9;
    static final long MON = 1000, TUE = 1001;

    @Test public void hisTimes() {
        assertEquals("08:00", ShiftTimes.clock(ShiftTimes.start(DAY)));
        assertEquals(720, ShiftTimes.dur(DAY));
        assertEquals("20:00", ShiftTimes.clock(ShiftTimes.start(NIGHT)));
        assertEquals(720, ShiftTimes.dur(NIGHT));
        assertEquals(1440, ShiftTimes.dur(X));
        assertEquals(360, ShiftTimes.dur(A));
        assertEquals("14:00", ShiftTimes.clock(ShiftTimes.start(B)));
        assertEquals(360, ShiftTimes.dur(B));
        assertEquals(1080, ShiftTimes.dur(AC));     // 18 counted hours; the break is not occupied
        assertEquals(1080, ShiftTimes.dur(BC));
    }

    @Test public void editedMinuteTimesReachCountdownAndAlarmTables() {
        try {
            ShiftTimes.reset();
            ShiftTimes.START[NIGHT] = 20 * 60 + 30;
            ShiftTimes.START[DAY] = 8 * 60 + 15;
            ShiftTimes.syncStore();
            assertEquals(1230, ShiftStore.START_MIN[NIGHT]);
            assertEquals(1950, ShiftStore.END_MIN[NIGHT]);
            assertEquals(495, ShiftStore.START_MIN[DAY]);
            assertEquals("20:30", ShiftTimes.clock(ShiftStore.START_MIN[NIGHT]));
        } finally {
            ShiftTimes.reset();
        }
    }

    @Test public void theAcBreakIsHisOwnTime() {
        // AC = A 08:00-14:00 + night 20:00-08:00. The 14:00-20:00 break is not occupied.
        assertEquals(2, ShiftTimes.spans(AC, MON).length);
        assertEquals(1, ShiftTimes.spans(DAY, MON).length);
    }

    @Test public void offAndLeaveNeverClash() {
        assertFalse(ShiftTimes.timed(OFF));
        assertFalse(ShiftTimes.timed(LEAVE));
    }
}
