package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The colour he picks in the first run survives the screen rebuilding. It lived only in the view's own array, so a
 * rebuild put the stored colour back and his choice was gone - which is how both hospitals ended up the same blue
 * (video 3, item 1). The unit pill is kept the same way.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupColourSurvivesTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void theColourAndTheUnitHePickedSurviveARebuild() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 1).commit();
        a.hidsC = null;
        a.render();
        SetupScreen ss = a.setupPage;
        assertNotNull("the hospital step is built", ss.pendingColour);
        int purple = MainActivity.PALETTE[5];
        ss.pendingColour[0] = purple;
        ss.pendingUnit[0] = DataLayer.UNITS[DataLayer.UNITS.length - 1];
        a.render();
        assertEquals("the colour he picked is still the one on the step", purple, ss.pendingColour[0]);
        assertEquals("and so is the unit", DataLayer.UNITS[DataLayer.UNITS.length - 1], ss.pendingUnit[0]);
    }
}
