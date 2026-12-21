package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.WindowManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding 24: the lock added FLAG_SECURE when it came up and nothing ever cleared it, so after one lock he
 * could not take a screenshot until he restarted the app, and screenshots are how he reports a problem.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ScreenshotFlagTest {

    private static boolean secure(MainActivity a) {
        return (a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0;
    }

    @Test public void unlockingGivesScreenshotsBack() {
        MainActivity a = AbsentPayTest.app();
        a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        assertTrue("the lock's flag is on", secure(a));
        a.lock.hide();
        assertFalse("unlocking takes it off again", secure(a));
    }
}
