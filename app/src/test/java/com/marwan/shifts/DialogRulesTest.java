package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * The dialogs that take a number refuse a wrong one, each in its own sheet: the year's leave allowance and the length
 * of a copied pattern. A value outside the range is not written and the box carries the reason.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class DialogRulesTest {

    private MainActivity app() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى").putInt("htu_0", 12).apply();
        a.hidsC = null;
        return a;
    }

    @Test public void theLeaveAllowanceRefusesMoreThanAYear() {
        MainActivity a = app();
        a.sp.edit().putInt("leaveTotal", 20).apply();
        a.ex.leaveDialog();
        EditText box = firstEdit(a);
        assertNotNull("the allowance box is on screen", box);
        box.setText("٤٠٠");
        click(a, Loc.s(R.string.s150));
        assertEquals("the saved allowance did not move", 20, a.sp.getInt("leaveTotal", 0));
        assertNotNull("the box says why", box.getError());
    }

    @Test public void thePatternLengthRefusesSevenShifts() {
        MainActivity a = app();
        a.ex.copyDialog();
        EditText box = firstEdit(a);
        assertNotNull(box);
        box.setText("٩");
        click(a, Loc.s(R.string.s191));
        assertNotNull("a length outside 1..6 is refused", box.getError());
    }

    @Test public void aGoodPatternLengthIsTaken() {
        MainActivity a = app();
        a.ex.copyDialog();
        EditText box = firstEdit(a);
        box.setText("٣");
        click(a, Loc.s(R.string.s191));
        assertNull("a length of three is a length", box.getError());
    }

    /** A sheet is a window of its own, so its views are read from the dialog, not from the activity behind it. */
    private android.view.View sheet(MainActivity a) {
        android.app.Dialog d = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        return d == null ? a.getWindow().getDecorView() : d.getWindow().getDecorView();
    }

    private EditText firstEdit(MainActivity a) {
        return edit(sheet(a));
    }

    private EditText edit(View v) {
        if (v instanceof EditText) return (EditText) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                EditText hit = edit(g.getChildAt(i));
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private void click(MainActivity a, String label) {
        TextView t = text(sheet(a), label);
        assertNotNull("the button " + label + " is on screen", t);
        t.performClick();
    }

    private TextView text(View v, String label) {
        if (v instanceof TextView && label.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView hit = text(g.getChildAt(i), label);
                if (hit != null) return hit;
            }
        }
        return null;
    }
}
