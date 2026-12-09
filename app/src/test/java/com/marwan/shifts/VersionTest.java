package com.marwan.shifts;

import static org.junit.Assert.*;

import org.junit.Test;

/** The release check compares versions, so the comparison itself has to be right before anything else is. */
public class VersionTest {

    @Test public void readsADottedNumberWithOrWithoutItsV() {
        assertArrayEquals(new int[]{4, 4, 4}, Version.parse("v4.4.4"));
        assertArrayEquals(new int[]{4, 4, 3, 1}, Version.parse("4.4.3.1"));
        assertArrayEquals(new int[]{4, 5}, Version.parse(" V4.5 "));
    }

    @Test public void refusesWhatIsNotADottedNumber() {
        assertNull(Version.parse(null));
        assertNull(Version.parse(""));
        assertNull(Version.parse("v"));
        assertNull(Version.parse("v4.4.4-beta"));
        assertNull(Version.parse("v4..4"));
        assertNull(Version.parse("v44444.1"));
    }

    @Test public void comparesByNumberAndNotByText() {
        assertTrue(Version.compare(new int[]{4, 4, 4}, new int[]{4, 4, 3, 1}) > 0);
        assertTrue(Version.compare(new int[]{4, 4, 10}, new int[]{4, 4, 9}) > 0);    // 10 is not less than 9
        assertEquals(0, Version.compare(new int[]{4, 4, 4}, new int[]{4, 4, 4, 0}));  // a missing part is a zero
        assertEquals(0, Version.compare(new int[]{4, 4, 4}, new int[]{4, 4, 4}));
    }

    @Test public void newerOnlyWhenTheTagIsActuallyNewer() {
        assertTrue(Version.newer("v4.4.4", "4.4.3.1"));
        assertFalse(Version.newer("v4.4.3.1", "4.4.4"));
        assertFalse(Version.newer("v4.4.4", "4.4.4"));
        assertFalse(Version.newer("nightly", "4.4.4"));      // a stray tag is never an update
        assertFalse(Version.newer("v4.4.4", null));
        assertFalse(Version.newer(null, "4.4.4"));
    }

    @Test public void plainDropsTheLeadingV() {
        assertEquals("4.4.4", Version.plain("v4.4.4"));
        assertEquals("4.4.4", Version.plain("4.4.4"));
        assertEquals("", Version.plain(null));
    }
}
