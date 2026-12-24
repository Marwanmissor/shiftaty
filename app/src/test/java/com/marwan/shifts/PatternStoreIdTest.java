package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * A pattern keeps a record id above nine (reviewer M6).
 *
 * The roster stores a record as one character, so its ids run from 0 to 35. The pattern's reader stopped at 9 and
 * threw the whole pattern away as damaged, so a pattern that named the tenth record was lost with nothing said.
 */
public class PatternStoreIdTest {

    @Test public void aPatternKeepsTheTenthRecordAndTheLastOne() {
        for (int h : new int[]{9, 10, 35}) {
            String text = PatternStore.encode(new int[]{0, 1}, new int[]{h, 0}, 2);
            int[][] back = PatternStore.decode(text);
            assertNotNull("the pattern with record " + h + " reads back: " + text, back);
            assertEquals("and keeps its record: " + text, h, back[1][0]);
        }
    }

    @Test public void aRecordPastTheLastOneIsStillRefused() {
        // 36 is the first id the roster has no character for, so a pattern naming it is damaged, not merely large
        assertNull(PatternStore.decode(PatternStore.encode(new int[]{0}, new int[]{ShiftStore.MAX_IDS}, 1)));
        assertNull(PatternStore.decode(PatternStore.encode(new int[]{0}, new int[]{-1}, 1)));
    }
}
