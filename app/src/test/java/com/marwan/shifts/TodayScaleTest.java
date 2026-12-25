package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The Today screen's four type steps are written out in its own class, so its initialiser never reaches UiKit's
 * Metrics table. This is the guard that keeps them the same scale: if either side moves, this fails and the two are
 * brought back together deliberately.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TodayScaleTest {

    @Test public void theFourStepsAreTheAppsOwnScale() {
        assertEquals("hero", UiKit.T_HERO, TodayScreen.F_HERO);
        assertEquals("title", UiKit.T_TITLE, TodayScreen.F_TITLE);
        assertEquals("body", UiKit.T_BODY, TodayScreen.F_BODY);
        assertEquals("micro", UiKit.T_MICRO, TodayScreen.F_MICRO);
    }

    @Test public void theStepsStillClimb() {
        assertEquals("the four steps are ordered smallest to largest",
                true, TodayScreen.F_HERO > TodayScreen.F_TITLE
                        && TodayScreen.F_TITLE > TodayScreen.F_BODY
                        && TodayScreen.F_BODY > TodayScreen.F_MICRO);
    }
}
