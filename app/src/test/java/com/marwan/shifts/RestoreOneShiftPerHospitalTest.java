package com.marwan.shifts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * A restored day must not hold two shifts at one hospital. The unique index is (layer, date, kind, hospital), so a
 * day string naming a day shift and a night at the same hospital stored both rows, and every count read 24 hours at
 * one place on one date. putShift has always written one shift per hospital per day; the restore now agrees.
 */
public class RestoreOneShiftPerHospitalTest {

    @Test public void twoKindsAtOneHospitalFoldToOneShift() {
        // kind 0 at hospital 0, then kind 1 at hospital 0
        assertEquals("one row for the hospital", 1, RosterDb.mergeRows("0000,1000").size());
        int[] only = RosterDb.mergeRows("0000,1000").values().iterator().next();
        assertEquals("the later shift keeps the place", 1, only[0]);
        assertEquals(0, only[1]);
    }

    @Test public void twoHospitalsStillKeepTwoShifts() {
        assertEquals("a day at two hospitals is two shifts, as it always was", 2, RosterDb.mergeRows("0000,0100").size());
    }

    @Test public void anOffDayIsNotFoldedIntoAShift() {
        assertEquals(2, RosterDb.mergeRows("0300,0000").size());
    }
}
