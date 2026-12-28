package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;

/**
 * Back inside the first run steps back, and on the first step it does nothing. It used to fall through to the "press
 * again to leave" toast, on a screen where leaving abandons the setup he is halfway through (his recording, item 7).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupBackTest {

    MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 2).commit();
        a.hidsC = null;
        a.render();
    }

    @Test public void backOnTheSecondStepGoesBackAStep() {
        a.handleBack();
        assertEquals("the flow moves back to the step before", 1, a.sp.getInt(SetupScreen.K_STEP, -1));
        assertTrue("and it is still running", a.sp.getBoolean(SetupScreen.K_RUNNING, false));
    }

    @Test public void backOnTheFirstStepSaysNothingAboutLeaving() {
        a.sp.edit().putInt(SetupScreen.K_STEP, 0).commit();
        a.render();
        a.handleBack();
        assertEquals("the step does not move", 0, a.sp.getInt(SetupScreen.K_STEP, -1));
        assertTrue("and the flow is still running", a.sp.getBoolean(SetupScreen.K_RUNNING, false));
        assertEquals("no leave-the-app toast on the setup screen", null, ShadowToast.getTextOfLatestToast());
    }
}
