package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The setup step's add button used to make the next hospital's record at once, so backing out of that step left a
 * nameless hospital in the roster, and Setup has no way to delete one. The record is made by its own Save now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupNoNamelessHospitalTest {

    @Test public void addingAStepMakesNoRecordUntilItIsSaved() throws Exception {
        MainActivity a = SetupShotTest.at(1, "ar", MainActivity.THEME_LIGHT);
        SetupScreen s = a.setupPage;
        assertTrue("the fixture has a setup screen", s != null);
        s.build(new android.widget.LinearLayout(a));
        // the first step, named and saved, then the add button, then backing out of the step it opens
        s.pendingAr.setText("مستشفى النور");
        s.pendingTgt.setText("17");
        s.addHospital();
        assertEquals("only the hospital he named is in the roster", 1, a.hospitals().size());
        assertEquals("and it is the one he named", "مستشفى النور",
                a.sp.getString("h" + a.hospitals().get(0), ""));
        assertTrue("the step he backed out of stood on a free record id", s.hid() >= 0);
    }
}
