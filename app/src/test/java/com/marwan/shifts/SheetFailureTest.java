package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;

/**
 * Muse's finding 25: a day sheet that failed to open did nothing at all, because the catch was silent. He taps a day
 * and the screen does not answer; the failure now says so.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SheetFailureTest {

    @Test public void aSheetThatCannotOpenSaysSo() {
        MainActivity a = AbsentPayTest.app();
        ShadowToast.reset();
        // a null fragment fails inside the transaction, which is the failure path
        a.showSheet(null);
        assertTrue("the failure is not silent any more", ShadowToast.getTextOfLatestToast() != null);
    }
}
