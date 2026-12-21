package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;

/** The target as he typed it: parsed in every way he can type it, stored exactly, carried over from hours unchanged. */
public class TargetCountTest {

    @Test public void readsEveryWayOfTypingIt() {
        assertEquals(TargetCount.of(17, 1), TargetCount.parse("17"));
        assertEquals(TargetCount.of(17, 1), TargetCount.parse("١٧"));
        assertEquals(TargetCount.of(17, 1), TargetCount.parse("۱۷"));
        assertEquals(TargetCount.of(17, 2), TargetCount.parse("٨٫٥"));
        assertEquals(TargetCount.of(17, 2), TargetCount.parse("8,5"));
        assertEquals(TargetCount.of(17, 2), TargetCount.parse("8.5"));
        assertEquals(TargetCount.of(167, 10), TargetCount.parse("١٦٫٧"));
        assertEquals(TargetCount.of(1, 2), TargetCount.parse(".5"));
        assertEquals(TargetCount.of(8, 1), TargetCount.parse("8."));
    }

    @Test public void anEmptyFieldIsNoTargetAndJunkIsNotZero() {
        assertEquals(TargetCount.NONE, TargetCount.parse(""));
        assertEquals(TargetCount.NONE, TargetCount.parse("  "));
        assertNull(TargetCount.parse("abc"));
        assertNull(TargetCount.parse("1.2.3"));
        assertNull(TargetCount.parse("-4"));
        assertNull(TargetCount.parse("."));
    }

    /** Fifty is the ceiling and it is a refusal, not a clamp: above it, or at or below zero, nothing is stored. */
    @Test public void theCeilingIsFiftyAndItIsRefused() {
        assertEquals(TargetCount.of(50, 1), TargetCount.parse("50"));
        assertEquals(TargetCount.of(50, 1), TargetCount.parse("٥٠"));
        assertEquals(TargetCount.of(17, 2), TargetCount.parse("٨٫٥"));
        assertNull("above the ceiling is refused, not clamped", TargetCount.parse("51"));
        assertNull(TargetCount.parse("9999999999"));
        assertNull("and so is zero", TargetCount.parse("0"));
        assertNull("and a negative", TargetCount.parse("-4"));
        assertNull(TargetCount.parse("1.2.3"));
        assertNull(TargetCount.parse("."));
    }

    /** The hours every older install holds become the count its screens already showed: nothing moves. */
    @Test public void hoursCarryOverToTheCountTheyShowed() {
        assertEquals(TargetCount.of(17, 1), TargetCount.ofHours(204, 12));
        assertEquals(TargetCount.of(15, 1), TargetCount.ofHours(180, 12));
        assertEquals(TargetCount.of(17, 2), TargetCount.ofHours(204, 24));
        assertEquals(TargetCount.of(50, 3), TargetCount.ofHours(200, 12));
        assertEquals(200.0 / 12, TargetCount.ofHours(200, 12).value(), 0);
        assertEquals(TargetCount.NONE, TargetCount.ofHours(0, 12));
        assertEquals(TargetCount.NONE, TargetCount.ofHours(204, 0));
    }

    @Test public void theStoredFormRoundTripsAndRejectsJunk() {
        for (TargetCount t : new TargetCount[]{TargetCount.of(17, 1), TargetCount.of(50, 3), TargetCount.of(17, 2), TargetCount.NONE}) {
            assertEquals(t, TargetCount.fromStore(t.store()));
            assertTrue(TargetCount.validStore(t.store()));
        }
        assertEquals(TargetCount.NONE, TargetCount.fromStore("x/3"));
        assertEquals(TargetCount.NONE, TargetCount.fromStore("3/0"));
        assertEquals(TargetCount.NONE, TargetCount.fromStore(null));
        assertFalse(TargetCount.validStore("3/0"));
        assertFalse(TargetCount.validStore("-3/1"));
    }
}
