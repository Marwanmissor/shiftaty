package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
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

}
