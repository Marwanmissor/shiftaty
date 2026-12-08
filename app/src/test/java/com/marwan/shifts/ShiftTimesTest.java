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

    @Test public void touchingIsNotOverlapping() {
        assertFalse(ShiftTimes.overlap(A, MON, B, MON));          // 14:00 edge
        assertFalse(ShiftTimes.overlap(DAY, MON, NIGHT, MON));     // 20:00 edge
        assertFalse(ShiftTimes.overlap(NIGHT, MON, DAY, TUE));     // night ends 08:00 as day starts
        assertFalse(ShiftTimes.overlap(A, MON, NIGHT, MON));       // his own example
        assertFalse(ShiftTimes.overlap(DAY, MON, NIGHT, TUE));
    }

    @Test public void sameTimeAcrossTwoHospitals() {
        assertTrue(ShiftTimes.overlap(DAY, MON, DAY, MON));
        assertTrue(ShiftTimes.overlap(NIGHT, MON, C, MON));
        assertTrue(ShiftTimes.overlap(A, MON, A, MON));
    }

    @Test public void longShiftsRunIntoTheNextMorning() {
        assertTrue(ShiftTimes.overlap(X, MON, NIGHT, MON));        // 24h covers the night
        assertFalse(ShiftTimes.overlap(X, MON, DAY, TUE));         // X ends 08:00, the day starts 08:00: touching
        assertFalse(ShiftTimes.overlap(AC, MON, DAY, TUE));        // AC ends 08:00 Tuesday: touching, not overlapping
        assertTrue(ShiftTimes.overlap(AC, MON, NIGHT, MON));       // AC covers Monday night
        assertFalse(ShiftTimes.overlap(BC, MON, DAY, TUE));        // BC ends 08:00 Tuesday: touching
        assertFalse(ShiftTimes.overlap(AC, MON, NIGHT, TUE));      // ends as the night starts
        assertFalse(ShiftTimes.overlap(BC, MON, A, TUE));          // B+night ends 08:00, A starts 08:00
    }

    @Test public void theAcBreakIsHisOwnTime() {
        // AC = A 08:00-14:00 + night 20:00-08:00. B is 14:00-20:00, exactly the gap: not a double booking.
        assertFalse(ShiftTimes.overlap(AC, MON, B, MON));
        assertFalse(ShiftTimes.overlap(BC, MON, A, MON));          // BC starts 14:00, A ends 14:00
        assertTrue(ShiftTimes.overlap(AC, MON, A, MON));           // AC includes A
        assertTrue(ShiftTimes.overlap(AC, MON, NIGHT, MON));       // and the night
        assertTrue(ShiftTimes.overlap(AC, MON, X, MON));
        assertFalse(ShiftTimes.overlap(AC, MON, DAY, TUE));        // ends 08:00, day starts 08:00
        assertTrue(ShiftTimes.overlap(BC, MON, B, MON));
        assertEquals(2, ShiftTimes.spans(AC, MON).length);
        assertEquals(1, ShiftTimes.spans(DAY, MON).length);
    }

    @Test public void offAndLeaveNeverClash() {
        assertFalse(ShiftTimes.overlap(OFF, MON, DAY, MON));
        assertFalse(ShiftTimes.overlap(LEAVE, MON, DAY, MON));
        assertFalse(ShiftTimes.timed(OFF));
        assertFalse(ShiftTimes.timed(LEAVE));
    }
}
