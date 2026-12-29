package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

/**
 * A mark survives the flags that ride beside it in a saved day.
 *
 * The status digits were read up to the first 'n' only, so a single-digit status followed by the make-up flag or the
 * answered flag read as no status at all. And when two entries folded into one, the leave-deducted flag was dropped.
 */
public class StatusFlagParseTest {

    @Test public void aMarkBesideAMakeUpOrAnsweredFlagIsStillRead() {
        assertEquals("an early shift with a make-up flag", ShiftStore.ST_EARLY, ShiftStore.parseStatus("001x"));
        assertEquals("an early shift that was answered", ShiftStore.ST_EARLY, ShiftStore.parseStatus("001a"));
        assertEquals("and two digits before a flag read as before", 16, ShiftStore.parseStatus("0016x"));
    }


    /**
     * A deducted leave keeps its flag when the entries fold. The old C entry is the night, so a plain night followed
     * by an old deducted one is the same shift twice - and the fold kept the marks and dropped the deduction, so the
     * target counted a leave he had already used.
     */
    @Test public void aDeductedLeaveKeepsItsFlagWhenTheEntriesFold() {
        List<int[]> rows = ShiftStore.parseAll("1016,7016x");
        assertEquals("one row", 1, rows.size());
        assertTrue("the deduction survives the fold", ShiftStore.leaveDeducted(rows.get(0)));
    }
}
