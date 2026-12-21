package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding: Dlg.Builder overrode the positive and the negative button but not the neutral one, and the app's
 * one neutral caller is the dialog that deletes a hospital for good. Its escape hatch, "back up now", was never
 * drawn: only Delete and No were there.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NeutralButtonTest {

    private static boolean hasText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (hasText(g.getChildAt(i), text)) return true;
        }
        return false;
    }

    @Test public void theNeutralButtonIsDrawn() {
        MainActivity a = AbsentPayTest.app();
        AlertDialog d = new Dlg.Builder(a)
                .setTitle("مسح المستشفى")
                .setMessage("لا يمكن الرجوع")
                .setNeutralButton("خد نسخة احتياطية", null)
                .setPositiveButton("امسح", null)
                .setNegativeButton("لأ", null)
                .show();
        assertNotNull("the box opened", d);
        View root = d.getWindow().getDecorView();
        assertTrue("the neutral button is on the box", hasText(root, "خد نسخة احتياطية"));
        assertTrue("and so is the positive", hasText(root, "امسح"));
        assertTrue("and the negative", hasText(root, "لأ"));
    }
}
