package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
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

    @Test public void theCounterTakesThePlaceOfTheTwoAnswers() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0").commit();
        Dlg.dismissAll();   // a sheet the start of the app left open is not this question's business
        UpdateDialog.maybeShow(a);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        UpdateDialog.Sheet sheet = UpdateDialog.lastSheet;
        assertTrue("the question opened", sheet != null);
        UpdateDialog.busyState(a, sheet);
        UpdateDialog.busy(sheet, a, 42);
        assertTrue("the primary is out of the way", sheet.now.getVisibility() != android.view.View.VISIBLE);
        assertTrue("and so is the secondary", sheet.later.getVisibility() != android.view.View.VISIBLE);
        String said = sheet.busy.getText().toString();
        assertTrue("the counter names the share that is down: " + said, said.contains(a.numLoc(42)));
    }

    @Test public void withoutASizeTheCounterReadsTheMegabytesSoFar() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0").commit();
        Dlg.dismissAll();   // a sheet the start of the app left open is not this question's business
        UpdateDialog.maybeShow(a);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        UpdateDialog.Sheet sheet = UpdateDialog.lastSheet;
        Sync.UPD_DONE = 3145728L;   // three megabytes, with the server having said nothing about the total
        Sync.UPD_LEN = -1;
        try {
            UpdateDialog.busyState(a, sheet);
            UpdateDialog.busy(sheet, a, -1);
            String said = sheet.busy.getText().toString();
            assertTrue("it says how much has come down: " + said, said.contains(a.numLoc(3.0)));
            assertEquals("and not a percentage it cannot know", false, said.contains("%") || said.contains("٪"));
        } finally { Sync.UPD_DONE = 0; Sync.UPD_LEN = 0; }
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
