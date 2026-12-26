package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.DatePickerDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * The date picker the swaps sheet opens is closed by the lock.
 *
 * The picker was created and shown without being registered with Dlg, so the lock's dismissAll left it standing over
 * the cover - the roster of swaps, with the names on it, readable on a locked phone. The photo viewer had the same hole
 * before 6e1dfe9 (Gemini on 03c92bb, 26 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SwapDateUnderLockTest {

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView && ((TextView) v).getText() != null) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    /** Every clickable TextView in the dialog: the two direction pills and the date pill. */
    private static void clicks(View v, List<View> out) {
        if (v instanceof TextView && v.isClickable()) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) clicks(g.getChildAt(i), out);
        }
    }

    @Test public void theLockClosesTheSwapsDatePicker() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        Extras ex = new Extras(a);
        ex.swapsDialog();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        android.app.AlertDialog sheet = null;
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof android.app.AlertDialog) sheet = (android.app.AlertDialog) d;
        assertNotNull("the swaps sheet is up", sheet);

        // the date pill carries the day it is about; the two direction pills carry their own words
        String label = ex.dlabel(ex.parseKey(MainActivity.key(a.today())));
        View pill = null;
        List<View> all = new ArrayList<>();
        clicks(sheet.getWindow().getDecorView(), all);
        List<String> seen = new ArrayList<>();
        texts(sheet.getWindow().getDecorView(), seen);
        for (View v : all) if (label.contentEquals(((TextView) v).getText())) pill = v;
        assertNotNull("the sheet has its date pill: " + seen, pill);

        pill.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        DatePickerDialog pick = null;
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof DatePickerDialog) pick = (DatePickerDialog) d;
        assertNotNull("the picker opened", pick);
        assertTrue("and it is on screen", pick.isShowing());

        Dlg.dismissAll();   // what the lock does before it puts its cover up
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        assertFalse("the lock closes the picker with everything else", pick.isShowing());
    }
}
