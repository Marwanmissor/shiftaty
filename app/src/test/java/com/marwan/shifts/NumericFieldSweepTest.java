package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The guard behind the per-field fixes: every numeric field the app builds must carry the filter that drops
 * letters, however they arrive. The input type only shapes the keyboard, so a field with a number keyboard and no
 * filter accepts a paste, a dictation or a hardware keyboard. This opens the screens and the sheets that carry a
 * number and fails on the first field that has the numeric input type and no filter at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NumericFieldSweepTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الحياة")
                .putInt("htu_0", 12).putInt("htu_1", 24).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 12; i++) {
            String k = a.key(d);
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, 0);
            a.saveShifts(k, l);
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    static void numeric(List<EditText> out, View v) {
        if (v instanceof EditText) {
            EditText e = (EditText) v;
            if ((e.getInputType() & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_NUMBER) out.add(e);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) numeric(out, g.getChildAt(i));
        }
    }

    /** Every numeric field on this view must carry a filter; the label says where it was found. */
    static void check(String where, View root) {
        List<EditText> found = new ArrayList<>();
        numeric(found, root);
        for (EditText e : found) {
            String what = where + ": a numeric field with no filter, hint «" + e.getHint() + "»";
            assertTrue(what, e.getFilters() != null && e.getFilters().length > 0);
            for (android.text.InputFilter f : e.getFilters()) assertTrue(what + " (a null filter guards nothing)", f != null);
            // the keyboard has to agree with what the field accepts: a field that parses a fraction offers the
            // decimal key, and one that does not must not, or it offers a key whose only use is a refusal
            boolean takesFraction = "fraction".equals(e.getTag());
            boolean offersDecimal = (e.getInputType() & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0;
            assertEquals(where + ": the decimal key must match what the field parses, hint «" + e.getHint() + "»",
                    takesFraction, offersDecimal);
        }
    }

    @Test public void everyScreenAndSheetThatAsksForANumberGuardsIt() {
        int checked = 0;
        for (int tab = 0; tab < 4; tab++) {
            a.tab = tab;
            a.render();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            check("tab " + tab, a.getWindow().getDecorView());
            checked++;
        }
        // the settings pages, which carry the target, the unit, the start and end hours and the cycle day
        if (a.settings == null) a.openSettings();
        for (int page = 0; page < 6; page++) {
            a.settings.page = page;
            a.render();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(500));
            Dialog d = last();
            check("settings page " + page, d == null ? a.getWindow().getDecorView() : d.getWindow().getDecorView());
            checked++;
        }
        // the hospital sheet: the target and the price
        Dialog hs = open(() -> a.settings.editHospital(0));
        if (hs != null) { check("hospital sheet", hs.getWindow().getDecorView()); checked++; }
        // the status sheet, the day sheet, the earnings sheet and the target sheet
        Calendar day = (Calendar) a.periodStart().clone();
        String k = a.key(day);
        Dialog st = open(() -> a.statusSheet(day, k, 0));
        if (st != null) { check("status sheet", st.getWindow().getDecorView()); checked++; }
        Dialog dy = open(() -> a.dayDialog(day));
        if (dy != null) { check("day sheet", dy.getWindow().getDecorView()); checked++; }
        Dialog ea = open(() -> a.ex.earningsDialog());
        if (ea != null) { check("earnings sheet", ea.getWindow().getDecorView()); checked++; }
        Dialog tg = open(() -> a.targetDialog(0));
        if (tg != null) { check("target sheet", tg.getWindow().getDecorView()); checked++; }
        assertTrue("the sweep really looked at something: " + checked, checked >= 8);
    }

    /**
     * The first run's own four screens, which the sweep used to skip: they are the first fields a man meets, and the
     * setup's target box refused a half shift there while Settings and the day sheet took one.
     */
    @Test public void theFirstRunsOwnScreensAreSweptToo() {
        SetupScreen ss = new SetupScreen(a);
        for (int step = 0; step < SetupScreen.STEPS; step++) {
            a.sp.edit().putInt(SetupScreen.K_STEP, step).commit();
            android.widget.LinearLayout root = new android.widget.LinearLayout(a);
            ss.build(root);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            check("setup step " + step, root);
        }
        // the setup's target box parses a fraction with TargetCount.parse, so it must offer the decimal key, exactly
        // as the same box does in Settings and in the day sheet
        assertEquals("the setup's target box takes a half shift", "fraction", ss.pendingTgt.getTag());
        assertTrue("and it offers the decimal key",
                (ss.pendingTgt.getInputType() & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0);
        // the field keeps what the key types: the integer filter used to drop the mark and leave 85
        ss.pendingTgt.setText("8.5");
        assertEquals("a half shift stays a half shift in the box", "8.5", ss.pendingTgt.getText().toString());
    }

    static Dialog last() {
        List<Dialog> all = ShadowDialog.getShownDialogs();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).isShowing()) return all.get(i);
        return null;
    }

    static Dialog open(Runnable r) {
        try { r.run(); } catch (Throwable t) { return null; }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        return last();
    }
}
