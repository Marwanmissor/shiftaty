package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * The alerts picker scrolls (the fourth review, item 4).
 *
 * At a small screen or at fontScale 1.3 the fields and the buttons under them were cut off the bottom of the dialog,
 * and a button he cannot reach is a setting he cannot make.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeadPickerScrollTest {

    private static boolean hasScrollAround(View v, String text) {
        if (v instanceof ScrollView) {
            if (holds((ViewGroup) v, text)) return true;
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                if (hasScrollAround(((ViewGroup) v).getChildAt(i), text)) return true;
        return false;
    }

    private static boolean holds(ViewGroup g, String text) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c instanceof TextView && text.contentEquals(((TextView) c).getText())) return true;
            if (c instanceof ViewGroup && holds((ViewGroup) c, text)) return true;
        }
        return false;
    }

    @Test public void thePickerOpensInAScrollView() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.settingsOpen = true;
        a.render();
        a.leadPicker();
        Dialog d = ShadowDialog.getLatestDialog();
        assertNotNull("the picker opened", d);
        assertTrue("and its content scrolls", hasScrollAround(d.getWindow().getDecorView(), Loc.s(R.string.lead_hint)));
    }
}
