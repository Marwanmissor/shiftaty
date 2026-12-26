package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The bottom bar, the open tab's block and the segment's track take the look's corner. The glass path used to pass a
 * fixed 18 while the flat path read the look, so five of the six looks drew the same bar.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BarShapeTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @org.junit.After public void real() { TestClock.real(); }

    @Test public void theBarTakesItsLooksCornerAndStaysABar() {
        java.util.Set<Integer> bars = new java.util.HashSet<>();
        for (int[] t : new int[][]{{UiKit.THEME_INK}, {UiKit.THEME_GLASS_DAY}, {UiKit.THEME_PAPER}, {UiKit.THEME_CLINICAL}}) {
            UiKit.applyTheme(a, t[0]);
            int radius = UiKit.themeAt(t[0]).m.radius;
            assertEquals("the bar's corner is the look's, capped at 18", Math.min(18, radius), Glass.barCorner());
            assertEquals("the open tab's block follows the same look", Math.min(14, radius), Glass.lensCorner());
            assertEquals("and the track too", Math.min(22, radius), Glass.trackCorner());
            assertTrue("the bar never becomes a capsule: " + Glass.barCorner(), Glass.barCorner() <= 18);
            bars.add(Glass.barCorner());
        }
        assertTrue("the looks do not share one bar shape: " + bars, bars.size() >= 3);
    }
}
