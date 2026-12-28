package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;

/**
 * Typing in the first run's hospital step survives the screen being rebuilt. He recorded the form emptying and coming
 * back while he typed: every field was filled from what was already saved, so a rebuild in the middle of a word threw
 * the word away. The step now keeps what is in its own fields.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupTypingSurvivesTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void whatHeTypedIsStillInTheFieldAfterARebuild() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 1).commit();
        a.hidsC = null;
        a.render();
        SetupScreen ss = a.setupPage;
        ss.pendingAr.setText("مستشفى النيل");
        ss.pendingEn.setText("Nile");
        ss.pendingTgt.setText("15");
        a.render();
        assertEquals("the Arabic name he typed is still in the field", "مستشفى النيل",
                ss.pendingAr.getText().toString());
        assertEquals("the English name too", "Nile", ss.pendingEn.getText().toString());
        assertEquals("and the target he typed", "15", ss.pendingTgt.getText().toString());
    }
}
