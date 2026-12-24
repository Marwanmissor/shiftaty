package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * «ملخص الشهر» opens its sheet (the third review, item 6).
 *
 * The sheet was built and handed to styled() with no show() on the end of it, so the button on the statistics screen
 * did nothing at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SummarySheetTest {

    @Test public void theMonthSummaryOpens() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.tab = 2;
        a.render();
        ((InsightsScreen) a.screens[2]).summarySheet();
        Dialog d = ShadowDialog.getLatestDialog();
        assertNotNull("a dialog was built", d);
        assertTrue("and it is showing", d.isShowing());
    }
}
