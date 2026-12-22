package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The update question at open. It is asked only when the release check has really found a newer version, and «مش
 * دلوقتي» is remembered for that release so it does not ask again until there is a newer one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdatePromptTest {

    private MainActivity open() {
        Sync.OFF = true;
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void nothingIsAskedWhenTheCheckFoundNothing() {
        MainActivity a = open();
        a.sp.edit().putBoolean(Sync.A_FOUND, false).putString(Sync.A_TAG, "").commit();
        assertFalse(UpdateDialog.wanted(a));
    }

    @Test public void aFoundReleaseIsAskedAbout() {
        MainActivity a = open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0").commit();
        assertTrue(UpdateDialog.wanted(a));
    }

    @Test public void puttingItOffIsRememberedForThatReleaseOnly() {
        MainActivity a = open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0")
                .putString(UpdateDialog.SKIP, "v5.1.0").commit();
        assertFalse("the release he put off is not asked about again", UpdateDialog.wanted(a));
        a.sp.edit().putString(Sync.A_TAG, "v5.2.0").commit();
        assertTrue("a newer one is", UpdateDialog.wanted(a));
    }
}
