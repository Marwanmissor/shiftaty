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
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * The two checking tools read every record (reviewer H7).
 *
 * The data check called a shift with no hospital out of anything that was not in the roster on screen, so a shift in
 * another roster or on a track was reported as missing. The month review counted a track's unanswered shifts and then
 * printed the hospitals only, and it read the manual backup's date alone, so a phone backed up weekly said it never
 * was.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CheckToolsTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }


    static MainActivity app() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى أ")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("hp1", 0)
                .putString("h2", "مستشفى بعيد").putInt("htu_2", 12).putBoolean("hOn2", false).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        return a;
    }

    static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    static List<String> dialogTexts(MainActivity a) {
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("a sheet opened", d);
        List<String> t = new ArrayList<>();
        texts(d.getWindow().getDecorView(), t);
        return t;
    }

    @Test public void theDataCheckDoesNotCallATracksShiftMissing() {
        MainActivity a = app();
        // a shift on the track, which is not one of the roster's hospitals
        Calendar d = (Calendar) a.today().clone();
        a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 1, 0, -1})));
        a.dataCheck();
        List<String> t = dialogTexts(a);
        String all = String.join("\n", t);
        assertTrue("the check passes: " + all, all.contains(Loc.s(R.string.check_ok)));
    }

    @Test public void theMonthReviewNamesTheTracksUnansweredShift() {
        MainActivity a = app();
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, -1);
        a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 1, 0, -1})));
        a.monthReview();
        List<String> t = dialogTexts(a);
        String all = String.join("\n", t);
        assertTrue("the track's line is printed: " + all, all.contains(a.hospName(1)));
        assertTrue("with its unanswered shift: " + all, all.contains(Loc.f(R.string.review_unanswered, a.hospName(1), MainActivity.ar(1))));
    }

    @Test public void theWeeklyBackupDateCounts() {
        MainActivity a = app();
        a.sp.edit().putLong("lastAuto", System.currentTimeMillis() - 86400000L).remove("lastBackup").commit();
        a.monthReview();
        List<String> t = dialogTexts(a);
        String all = String.join("\n", t);
        assertTrue("the weekly copy's date is shown: " + all, !all.contains(Loc.s(R.string.review_no_backup)));
    }
}
