package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The report's hospital colour bar ends where its key ends (the third review, item 9).
 *
 * It was drawn from W/2 - 150 to W/2 - 60 + 300, so its two ends disagreed by sixty pixels and the last hospital's
 * colour ran past the name under it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReportBarTest {

    @Test public void theBarIsThreeHundredWideFromItsOwnStart() {
        float left = Extras.barLeft(595f);
        assertEquals("the bar starts at the page's own text edge", 237.5f, left, 0.01f);
        for (int n : new int[]{1, 2, 3, 4}) {
            float right = left + n * Extras.barSegment(n);
            assertEquals("a bar of " + n + " hospitals ends at the same place", left + 300f, right, 0.01f);
        }
    }
}
