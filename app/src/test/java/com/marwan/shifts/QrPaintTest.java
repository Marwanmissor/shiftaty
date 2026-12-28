package com.marwan.shifts;

import static org.junit.Assert.assertFalse;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The QR code is drawn hard-edged.
 *
 * Anti-aliasing blurred every module's edge into the white around it, and a scanner reading a blurred edge can take a
 * module for a gap.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class QrPaintTest {

    @Test public void theCodeIsNotSmoothed() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertFalse("a QR module is a square, not a soft edge", new ShareApp.Code(a).p.isAntiAlias());
    }
}
