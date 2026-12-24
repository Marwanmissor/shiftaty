package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The legend's bullets sit between its parts, not after the last one (the fourth review, item 2).
 *
 * The condition also read the part's own index in the row, and in English the row is drawn in the same order it
 * reads: the last part got a bullet behind it, so the page ended every legend with a dot pointing at nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LegendDotsTest {

    @Test public void oneBulletBetweenTwoParts() {
        int n = 4, bullets = 0;
        for (int i = 0; i < n; i++) if (RosterPaint.separatorAfter(i, n)) bullets++;
        assertEquals("three bullets for four parts", n - 1, bullets);
        assertTrue("and none after the last", !RosterPaint.separatorAfter(n - 1, n));
        assertTrue("a single part carries no bullet", !RosterPaint.separatorAfter(0, 1));
    }
}
