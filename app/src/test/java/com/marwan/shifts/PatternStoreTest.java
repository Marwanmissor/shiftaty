package com.marwan.shifts;

import static org.junit.Assert.*;
import org.junit.Test;

public class PatternStoreTest {
    @Test public void roundTrip() {
        String s = PatternStore.encode(new int[]{0, 1, -1, -1}, new int[]{0, 2, 0, 0}, 4);
        assertEquals("0:0,1:2,-1:0,-1:0", s);
        int[][] d = PatternStore.decode(s);
        assertNotNull(d);
        assertArrayEquals(new int[]{0, 1, -1, -1}, d[0]);
        assertArrayEquals(new int[]{0, 2, 0, 0}, d[1]);
    }
    @Test public void rejectsGarbage() {
        assertNull(PatternStore.decode(null));
        assertNull(PatternStore.decode(""));
        assertNull(PatternStore.decode("a:b"));
        assertNull(PatternStore.decode("0"));
        assertNull(PatternStore.decode("12:0"));      // unknown kind
        // a record id runs to the roster's own bound, so the first id it has no character for is the out-of-range one
        assertNull(PatternStore.decode("0:" + ShiftStore.MAX_IDS));
        assertNull(PatternStore.decode("0:0,0:0,0:0,0:0,0:0,0:0,0:0,0:0,0:0")); // longer than MAX
    }
    @Test public void nextWalksWholeCycle() {
        int k = PatternStore.SKIP;
        for (int i = 0; i < PatternStore.CYCLE.length; i++) k = PatternStore.next(k);
        assertEquals(PatternStore.SKIP, k);
        assertEquals(PatternStore.SKIP, PatternStore.next(99));
    }
    @Test public void slotWrapsAndHandlesNegative() {
        assertEquals(0, PatternStore.slotFor(0, 4));
        assertEquals(3, PatternStore.slotFor(7, 4));
        assertEquals(3, PatternStore.slotFor(-1, 4));
        assertEquals(0, PatternStore.slotFor(5, 0));
    }

    @Test public void fillEmptyOnlySkipsTakenDaysAndEmptySlots() {
        // the normal button writes every editable day, whatever is on it
        assertTrue(PatternStore.fillable(false, 0, false));
        assertTrue(PatternStore.fillable(false, 0, true));
        assertTrue(PatternStore.fillable(false, PatternStore.SKIP, true));
        // the fill-only button writes a day only when the pattern has a shift for it and the day is still empty
        assertTrue(PatternStore.fillable(true, 0, false));
        assertFalse(PatternStore.fillable(true, 0, true));
        assertFalse(PatternStore.fillable(true, PatternStore.SKIP, false));
        assertFalse(PatternStore.fillable(true, PatternStore.SKIP, true));
    }
}
