package com.marwan.shifts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * A day coming in from a backup file must not hold two shifts at one hospital: the rows are indexed by
 * (layer, date, kind, hospital), so a file naming a day shift and a night at one place on one date landed 24 hours
 * there. The fold is the restore's, not the reader's: a legacy day on the phone keeps whatever it holds.
 */
public class RestoreOneShiftPerHospitalTest {

    @Test public void twoKindsAtOneHospitalFoldToOneShift() {
        // kind 0 at hospital 0, then kind 1 at hospital 0: the later shift keeps the place
        assertEquals("10", RosterDb.oneShiftPerHospital("0000,1000"));
    }

    @Test public void twoHospitalsStillKeepTwoShifts() {
        assertEquals("00,01", RosterDb.oneShiftPerHospital("0000,0100"));
    }

    @Test public void anOffDayIsNotFoldedIntoAShift() {
        assertEquals("03,00", RosterDb.oneShiftPerHospital("0300,0000"));
    }

    @Test public void theMarksOfBothAreKept() {
        // the night's early mark and the day shift's lateness both survive the fold
        assertEquals("1003", RosterDb.oneShiftPerHospital("0001,1002"));
    }
}
