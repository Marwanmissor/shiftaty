package com.marwan.shifts;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Item 7: the status sheet. The states the app counts as one-tap pills, a tap that writes at once, the note asked
 * only for خصم, and an edit of the shift itself that leaves the attendance alone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class StatusSheetTest {

    private MainActivity a;
    private String k;

    @Before public void fresh() {
        // this class owns its roster file: reset() alone keeps it, so a row another class wrote would still be here
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        k = a.key(d);
        // this class owns its day as well as its roster file: putShift carries the state of a row it replaces, so a
        // day another test in the same run had already marked خصم came back with the reason field open and the sheet
        // was read as if he had chosen خصم before touching anything
        a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
    }

    static View find(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().equals(text)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View r = find(g.getChildAt(i), text); if (r != null) return r; }
        }
        return null;
    }

    static AlertDialog last() {
        List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i) instanceof AlertDialog) return (AlertDialog) all.get(i);
        return null;
    }

    int status() { List<int[]> l = a.shiftsOn(k); return l.isEmpty() || l.get(0).length < 3 ? 0 : l.get(0)[2]; }

    @Test public void aPillWritesTheStateAtOnce() {
        a.statusSheet((Calendar) a.periodStart().clone(), k, 0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = last();
        assertNotNull("the status sheet opened", dlg);
        View late = find(dlg.getWindow().getDecorView(), a.ST_NAME[1]);
        assertNotNull("the late pill is there", late);
        late.performClick();
        assertTrue("the state is written with the tap, no save", ShiftStore.has(status(), ShiftStore.ST_LATE));
    }

    @Test public void theNoteIsAskedForOnlyWithDeduct() {
        a.statusSheet((Calendar) a.periodStart().clone(), k, 0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertFalse("no reason field before خصم", carries(last().getWindow().getDecorView(), Loc.s(R.string.s42)));
        View deduct = find(last().getWindow().getDecorView(), a.ST_NAME[2]);
        deduct.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("and it is there with خصم", carries(last().getWindow().getDecorView(), Loc.s(R.string.s42)));
    }

    static boolean carries(View v, String needle) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (carries(g.getChildAt(i), needle)) return true;
        }
        return false;
    }

    @Test public void changingTheCodeKeepsTheAttendance() {
        List<int[]> l = a.shiftsOn(k);
        l.set(0, new int[]{0, 0, ShiftStore.ST_LATE | ShiftStore.ST_DEDUCT, -1, ShiftStore.LEAVE_DEDUCTED});
        a.saveShifts(k, l);
        l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);                 // D becomes N: an edit of the shift, not of its attendance
        a.saveShifts(k, l);
        List<int[]> after = a.shiftsOn(k);
        assertEquals("one row, the new code", 1, after.size());
        assertEquals("the night", 1, after.get(0)[0]);
        assertEquals("the late mark is still there", ShiftStore.ST_LATE, after.get(0)[2] & ShiftStore.ST_LATE);
        assertEquals("and the deduction", ShiftStore.ST_DEDUCT, after.get(0)[2] & ShiftStore.ST_DEDUCT);
        assertEquals("and the leave flag", ShiftStore.LEAVE_DEDUCTED, ShiftStore.leaveFlagOf(after.get(0)));
    }

    @Test public void theSixStatesAreTheOnesTheAppCounts() {
        // five shown states, and the retired sixth is not offered: no new state, and none of the counted ones lost
        assertEquals("the app counts five states", 5, ShiftStore.ST_BIT.length);
        assertEquals("early, late, deduct, leave, absent",
                Arrays.toString(new int[]{ShiftStore.ST_EARLY, ShiftStore.ST_LATE, ShiftStore.ST_DEDUCT, ShiftStore.ST_LEAVE, ShiftStore.ST_ABSENT}),
                Arrays.toString(ShiftStore.ST_BIT));
    }
}
