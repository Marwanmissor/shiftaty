package com.marwan.shifts;

import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The update sheet keeps its two views in statics so its own screens can finish what a dismissal started; a screen that
 * is going away must not be held by them, which is the whole of the leak the release review listed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdateLeakTest {

    @Test public void aScreenThatGoesAwayTakesTheSheetWithIt() {
        org.robolectric.android.controller.ActivityController<MainActivity> ctl =
                Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        UpdateDialog.lastBox = a.dialogBox();
        UpdateDialog.lastSheet = new UpdateDialog.Sheet();
        ctl.pause().stop().destroy();
        assertNull("the box is not held after the screen is gone", UpdateDialog.lastBox);
        assertNull("and neither is the sheet", UpdateDialog.lastSheet);
    }
}
