package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The four defects the external review of 54006797 found, each held by a test that fails on that head.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExternalReviewTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        a.periodOffset = 0;
    }

    @After public void real() { TestWait.wipe(); Sync.OFF = false; }

    private String day(int offset) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, offset);
        return a.key(c);
    }

    /** A plain leave day: a rest day carrying the leave mark, which is how the app stores one. */
    private void plainLeave(String k) {
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{3, 0, ShiftStore.ST_LEAVE});
        a.saveShifts(k, l);
    }

    private void work(String k, int kind, int hosp) {
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, hosp);
        a.saveShifts(k, l);
    }

    private static boolean has(List<int[]> l, int kind, int st) {
        for (int[] x : l) if (x[0] == kind && ShiftStore.isLeave(x.length > 2 ? x[2] : 0) == ShiftStore.isLeave(st)) return true;
        return false;
    }

    /**
     * D1: a rest day and a plain leave day belong to the day, not to a hospital, and both are stored against record 0.
     * Deleting record 0 by its hospital column took every rest and every plain leave day with it.
     */
    @Test public void deletingTheFirstHospitalKeepsTheRestAndPlainLeaveDays() {
        String l1 = day(2), l2 = day(3), l3 = day(4), w = day(5);
        plainLeave(l1);
        plainLeave(l2);
        plainLeave(l3);
        work(w, 0, 0);
        assertTrue("the leave days are there to begin with",
                has(a.shiftsOn(l1), 3, ShiftStore.ST_LEAVE) && has(a.shiftsOn(l2), 3, ShiftStore.ST_LEAVE)
                        && has(a.shiftsOn(l3), 3, ShiftStore.ST_LEAVE));
        a.db().removeHospital(0);
        DataLayer.clearCaches();
        int left = 0;
        for (String k : new String[]{l1, l2, l3}) if (has(a.shiftsOn(k), 3, ShiftStore.ST_LEAVE)) left++;
        assertEquals("all three plain leave days survive the hospital going", 3, left);
        assertTrue("while the hospital's own work shift does go", a.shiftsOn(w).isEmpty());
    }

    /** The control carrying one string, found the way every other check finds one: by the words on it. */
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

    private void idle() { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); }

    private MainActivity calendar() {
        a.tab = 1;
        a.render();
        return a;
    }

    /**
     * D2: the sheet opens on the day's shift, so after its row is deleted the sheet still names that shift - and the
     * save, finding nothing like it on the day, put it back with none of its marks and without its note.
     */
    @Test public void deletingTheLastShiftAndSavingDoesNotPutItBack() {
        MainActivity a = calendar();
        String k = a.key(a.today());
        a.saveShifts(k, new ArrayList<int[]>());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        a.db().setNote("d", k, 0, 0, "\u0645\u0644\u0627\u062d\u0638\u0629");
        a.render();
        assertTrue("the day has its shift and its note", a.shiftsOn(k).size() == 1
                && a.db().getNote("d", k, 0, 0).length() > 0);

        a.cellViews.get(k).performClick();
        idle();
        AlertDialog dlg = ShadowAlertDialog.getLatestAlertDialog();
        assertTrue("the tap opened the day sheet", dlg != null && dlg.isShowing());
        TextView del = button(dlg.getWindow().getDecorView(), Loc.s(R.string.s31));
        assertTrue("the sheet offers the row's delete", del != null);
        del.performClick();
        idle();
        assertTrue("the delete takes the shift off the day", a.shiftsOn(k).isEmpty());
        TextView save = button(dlg.getWindow().getDecorView(), Loc.s(R.string.saveonly));
        assertTrue("the sheet still offers its save", save != null);
        save.performClick();
        idle();
        assertTrue("and the save does not put the shift back", a.shiftsOn(k).isEmpty());
        assertEquals("nor its note back with it", "", a.db().getNote("d", k, 0, 0));
    }

    /**
     * D3: the notification's answers are for a shift he has not answered. «في الميعاد» wrote no status at all, and
     * the marks went through a toggle that clears leave and absence, so an answer tapped from the shade took the
     * leave he had already recorded on the shift off it.
     */
    @Test public void aNotificationAnswerLeavesARecordedLeaveAlone() {
        MainActivity a = calendar();
        String k = a.key(a.today());
        a.saveShifts(k, new ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, ShiftStore.ST_LEAVE})));
        android.content.Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        assertEquals("the shift is on leave to begin with",
                ShiftStore.ST_LEAVE, a.shiftsOn(k).get(0)[2]);
        Reminder.markShift(ctx, k, 0, 0, 0);
        assertEquals("«في الميعاد» from the shade does not overturn it",
                ShiftStore.ST_LEAVE, a.shiftsOn(k).get(0)[2]);
        Reminder.markShift(ctx, k, 0, 0, ShiftStore.ST_LATE);
        assertEquals("nor does a late answer", ShiftStore.ST_LEAVE, a.shiftsOn(k).get(0)[2]);
        assertTrue("while the tap is still recorded as the answer", ShiftStore.answered(a.shiftsOn(k).get(0)));
    }

    /** The same for an absence, and an unanswered shift still takes the answer it is given. */
    @Test public void aNotificationAnswerLeavesARecordedAbsenceAloneAndStillAnswersAPlainShift() {
        MainActivity a = calendar();
        android.content.Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        String abs = a.key(a.today());
        a.saveShifts(abs, new ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, ShiftStore.ST_ABSENT})));
        Reminder.markShift(ctx, abs, 0, 0, 0);
        assertEquals("«في الميعاد» keeps the absence", ShiftStore.ST_ABSENT, a.shiftsOn(abs).get(0)[2]);
        Calendar c = (Calendar) a.today().clone();
        c.add(Calendar.DAY_OF_MONTH, 1);
        String plain = a.key(c);
        a.saveShifts(plain, new ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, 0})));
        Reminder.markShift(ctx, plain, 0, 0, ShiftStore.ST_LATE);
        assertEquals("a plain shift still takes the mark it is given",
                ShiftStore.ST_LATE, a.shiftsOn(plain).get(0)[2]);
    }
}
