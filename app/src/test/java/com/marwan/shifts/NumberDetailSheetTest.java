package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * «الرقم ده جاي منين» as he asked for it (1 January, from the outside review's section 3): the sheet opens on the
 * exceptions - absence, deduction, late, leave - for the hospital he tapped and nothing else, and the shifts that
 * went to plan are behind one disclosure. The sheet that existed listed every shift of the period with the attended
 * ones first, so a month of on-time shifts hid the two that were deducted.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NumberDetailSheetTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH_EARLY);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
    }

    @After public void real() { TestClock.real(); Sync.OFF = false; }

    private String day(int offset) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, offset);
        return a.key(c);
    }

    private void put(int offset, int kind, int hosp, int st) {
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{kind, hosp, st, -1});
        a.saveShifts(day(offset), l, false);
    }

    /** The day as the sheet prints it: its name, its number and the month. */
    private String when(int offset) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, offset);
        return MainActivity.DAYS[(c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7] + " "
                + MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)];
    }

    private List<String> texts() {
        AlertDialog dlg = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the sheet is up", dlg);
        List<String> out = new ArrayList<>();
        collect(dlg.getWindow().getDecorView(), out);
        return out;
    }

    private static void collect(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    /** Whether a row is actually on the screen: a row inside a closed container is drawn nowhere. */
    private static boolean shown(View v) {
        View p = v;
        while (p != null) {
            if (p.getVisibility() != View.VISIBLE) return false;
            p = p.getParent() instanceof View ? (View) p.getParent() : null;
        }
        return true;
    }

    private static boolean has(List<String> t, String s) {
        for (String x : t) if (x.contains(s)) return true;
        return false;
    }

    /** The first control whose words contain this, for rows whose text carries more than the day. */
    private static TextView row(View v, String part) {
        if (v instanceof TextView && ((TextView) v).getText().toString().contains(part)) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = row(g.getChildAt(i), part);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static TextView button(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = button(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); }

    /** The month this test reads: four exceptions for hospital 0, three shifts that went to plan, one at hospital 1. */
    private void aMonthWithExceptions() {
        put(1, 0, 0, ShiftStore.ST_ABSENT);                                  // absence
        put(2, 1, 0, ShiftStore.ST_LATE | ShiftStore.ST_DEDUCT);             // late AND deducted
        a.db().setNote("d", day(2), 1, 0, "سبب الخصم");
        put(3, 2, 0, ShiftStore.ST_LATE);                                    // late only
        put(4, 0, 0, ShiftStore.ST_LEAVE);                                   // leave on a shift
        put(5, 5, 0, 0);                                                     // on time
        put(6, 6, 0, ShiftStore.ST_EARLY);                                   // early
        put(20, 0, 0, 0);                                                    // still ahead
        put(7, 0, 1, ShiftStore.ST_ABSENT);                                  // another hospital
        a.render();
    }

    @Test public void theSheetOpensOnTheExceptionsAndNothingElse() {
        aMonthWithExceptions();
        a.numberDetail(0);
        idle();
        List<String> t = texts();
        assertTrue("the absence is there: " + t, has(t, when(1)));
        assertTrue("the deduction is there", has(t, when(2)));
        assertTrue("the late shift is there", has(t, when(3)));
        assertTrue("the leave is there", has(t, when(4)));
        AlertDialog dlg = ShadowAlertDialog.getLatestAlertDialog();
        View decor = dlg.getWindow().getDecorView();
        assertFalse("an on-time shift is not an exception", shown(row(decor, when(5))));
        assertFalse("nor is an early one", shown(row(decor, when(6))));
        assertFalse("nor is a shift still ahead", shown(row(decor, when(20))));
        assertNull("and another hospital's shift is never in this sheet", row(decor, when(7)));
    }

    @Test public void aLateShiftThatWasDeductedIsUnderTheDeductionWithItsReason() {
        aMonthWithExceptions();
        a.numberDetail(0);
        idle();
        List<String> t = texts();
        assertTrue("its reason is printed", has(t, "سبب الخصم"));
        int n = 0;
        for (String x : t) if (x.contains(when(2))) n++;
        assertEquals("the row appears once, under one group and not under two: " + t, 1, n);
    }

    @Test public void aDeductionWithNoReasonSaysSo() {
        put(2, 1, 0, ShiftStore.ST_DEDUCT);
        a.render();
        a.numberDetail(0);
        idle();
        assertTrue("the row says there is no reason", has(texts(), Loc.s(R.string.num_detail_no_reason)));
    }

    @Test public void aLeaveTakenAsMakeUpIsToldApartFromAPlainOne() {
        put(4, 3, 0, ShiftStore.ST_LEAVE);      // a plain leave day
        put(9, 0, 0, ShiftStore.ST_LEAVE);      // leave on a shift
        // the second one is marked as deducted from the target: the sheet must not print the two the same way
        List<int[]> l = a.shiftsOn(day(9));
        l.set(0, ShiftStore.withDeducted(l.get(0)));
        a.saveShifts(day(9), l, false);
        a.render();
        a.numberDetail(0);
        idle();
        List<String> t = texts();
        assertTrue("the plain leave is there", has(t, when(4)));
        assertTrue("and the make-up leave carries its own word", has(t, Loc.s(R.string.num_detail_makeup)));
    }

    @Test public void theDetailsOpenOnOneTapAndCloseOnTheNext() {
        aMonthWithExceptions();
        a.numberDetail(0);
        idle();
        AlertDialog dlg = ShadowAlertDialog.getLatestAlertDialog();
        AlertDialog open = ShadowAlertDialog.getLatestAlertDialog();
        TextView hidden = row(open.getWindow().getDecorView(), when(5));
        assertTrue("the on-time shift is drawn", hidden != null);
        assertFalse("and it is behind the disclosure", shown(hidden));
        TextView show = button(dlg.getWindow().getDecorView(), Loc.s(R.string.num_detail_show_all));
        assertNotNull("the disclosure is there", show);
        show.performClick();
        idle();
        assertTrue("one tap shows the shifts that went to plan", has(texts(), when(5)));
        assertTrue("and the ones still ahead", has(texts(), when(20)));
        TextView hide = button(dlg.getWindow().getDecorView(), Loc.s(R.string.num_detail_hide_all));
        assertNotNull("the same row now offers to hide them", hide);
        hide.performClick();
        idle();
        TextView closed = row(ShadowAlertDialog.getLatestAlertDialog().getWindow().getDecorView(), when(5));
        assertFalse("and closes them again", shown(closed));
    }

    @Test public void aRowOpensTheDayItNames() {
        aMonthWithExceptions();
        a.numberDetail(0);
        idle();
        AlertDialog dlg = ShadowAlertDialog.getLatestAlertDialog();
        TextView line = row(dlg.getWindow().getDecorView(), when(1));
        assertNotNull("the absence row is there", line);
        assertTrue("and it is a control", line.isClickable() || line.hasOnClickListeners());
        line.performClick();
        idle();
        assertEquals("it opens that day", day(1), a.openDayKey);
    }
}
