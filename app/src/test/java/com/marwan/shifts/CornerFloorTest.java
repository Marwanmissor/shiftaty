package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * No theme is drawn square (his voice note, 24 December: soften the sharp corners in every theme).
 *
 * The flat directions were square by design and the month grid's cells went through that clamp, so the biggest
 * surface on the screen was the sharpest. One floor, the same in every direction.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CornerFloorTest {

    @Test public void theFloorIsTheSameInEveryTheme() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        for (int t = 0; t < 14; t++) {
            UiKit.applyTheme(RuntimeEnvironment.getApplication(), t);
            int r = UiKit.rr(2);
            assertTrue("theme " + t + " draws nothing sharper than the floor", r >= UiKit.RADIUS_FLOOR);
            assertEquals("and a larger radius is kept as asked", 24, UiKit.rr(24));
            assertTrue("the box helper has a floor too", UiKit.soft(2) >= UiKit.RADIUS_FLOOR);
        }
    }
}
