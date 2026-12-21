package com.marwan.shifts;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Item 8's coverage, per sheet. The behaviour is proven in NumberFieldTest; this opens each sheet that carries a
 * number and types a letter into every numeric field it finds, so a field added later cannot slip past the filter.
 * Each sheet must yield at least one numeric field, or the test would pass for the wrong reason - which is what the
 * first sweep did when it found none of them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NumericSweepTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1").putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
    }

    static void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); }

    static void collect(View v, List<EditText> out) {
        if (v instanceof EditText) out.add((EditText) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    static boolean numeric(EditText e) {
        return (e.getInputType() & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_NUMBER;
    }

    /** Types letters into every numeric field under this view and returns how many it checked. */
    static int sweep(View root) {
        List<EditText> all = new ArrayList<>();
        collect(root, all);
        int n = 0;
        for (EditText e : all) {
            if (!numeric(e)) continue;
            e.setText("12abc");
            idle();
            String t = e.getText().toString();
            assertTrue("letters must not land in a number field, got «" + t + "»", !t.matches(".*[A-Za-z].*"));
            assertNotNull("the field says why", e.getError());
            n++;
        }
        return n;
    }

    static AlertDialog last() {
        List<android.app.Dialog> shown = ShadowDialog.getShownDialogs();
        for (int i = shown.size() - 1; i >= 0; i--) if (shown.get(i) instanceof AlertDialog) return (AlertDialog) shown.get(i);
        return null;
    }

    @Test public void theTargetSheet() {
        a.targetDialog(0);
        idle();
        assertTrue("the target sheet carries a number", sweep(last().getWindow().getDecorView()) >= 1);
    }

    @Test public void theLeaveSheet() {
        a.ex.leaveDialog();
        idle();
        assertTrue("the leave sheet carries a number", sweep(last().getWindow().getDecorView()) >= 1);
    }

    @Test public void theEarningsSheet() {
        a.ex.earningsDialog();
        idle();
        assertTrue("the earnings sheet carries a number", sweep(last().getWindow().getDecorView()) >= 1);
    }

    @Test public void theHospitalSheet() {
        a.openSettings();
        idle();
        AlertDialog d = a.settings.editHospital(0);
        idle();
        assertTrue("the hospital sheet carries numbers", sweep(d.getWindow().getDecorView()) >= 1);
    }
}
