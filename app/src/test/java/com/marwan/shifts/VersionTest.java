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
        assertNull(Version.parse("v4.4.4-beta"));      // a beta with no number is not a version
        assertNull(Version.parse("v5.0.0-rc1"));
        assertNull(Version.parse("v5.0.0-beta0"));
        assertNull(Version.parse("v5.0.0-beta"));
        assertNull(Version.parse("v4..4"));
        assertNull(Version.parse("v44444.1"));
    }

    @Test public void readsABetaTailAndKeepsItsNumber() {
        assertArrayEquals(new int[]{5, 0, 0}, Version.parse("v5.0.0-beta2"));
        assertArrayEquals(new int[]{5, 0, 0}, Version.parse("5.0.0-beta2"));
        assertArrayEquals(new int[]{5, 0, 0}, Version.parse(" V5.0.0-BETA2 "));
        assertEquals(2, Version.betaOf("v5.0.0-beta2"));
        assertEquals(12, Version.betaOf("v5.0.0-beta12"));
        assertEquals(0, Version.betaOf("v5.0.0"));
        assertEquals(-1, Version.betaOf("v4.4.4-beta"));
    }

    @Test public void aBetaSortsAboveTheReleaseBeforeItAndBelowItsOwnRelease() {
        assertTrue(Version.newer("v5.0.0-beta2", "4.9.1"));     // reaches a phone still on 4.9.1
        assertFalse(Version.newer("v5.0.0-beta2", "5.0.0-beta2"));
        assertTrue(Version.newer("v5.0.0-beta2", "5.0.0-beta1"));
        assertFalse(Version.newer("v5.0.0-beta1", "5.0.0-beta2"));
        assertTrue(Version.newer("v5.0.0", "5.0.0-beta2"));      // the release beats its own beta
        assertFalse(Version.newer("v5.0.0-beta2", "5.0.0"));
        assertTrue(Version.newer("v4.9.2", "4.9.1"));
    }

    @Test public void aTagThatIsNotAVersionIsStillNeverAnUpdate() {
        assertFalse(Version.newer("nightly", "5.0.0-beta2"));
        assertFalse(Version.newer("v5.0.0-rc1", "4.9.1"));
        assertFalse(Version.newer("v5.0.0-beta", "4.9.1"));
        assertFalse(Version.newer("v5.0.0-beta2", "nightly"));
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
