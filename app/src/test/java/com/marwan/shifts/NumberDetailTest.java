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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * «الرقم ده جاي منين» names the three groups it always had (reviewer H6).
 *
 * It listed every non-leave shift as counted, future ones included, an X as one shift, and it called leave «متشال»
 * although leave stays in the roster. It now says which shifts he has been in, which are still ahead, and which are
 * leave or absence, each with what it is worth in that hospital's units.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NumberDetailTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH_EARLY); }


    static MainActivity app() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        Calendar past = (Calendar) a.today().clone();
        past.add(Calendar.DAY_OF_MONTH, -2);
        Calendar ahead = (Calendar) a.today().clone();
        ahead.add(Calendar.DAY_OF_MONTH, 2);
        Calendar leave = (Calendar) a.today().clone();
        leave.add(Calendar.DAY_OF_MONTH, 1);
        a.saveShifts(a.key(past), new ArrayList<>(Arrays.asList(new int[]{2, 0, 0, -1})));   // an X, two units
        a.saveShifts(a.key(ahead), new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
        a.saveShifts(a.key(leave), new ArrayList<>(Arrays.asList(new int[]{0, 0, ShiftStore.ST_LEAVE, -1})));
        return a;
    }

    static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    /**
     * Every group is still named and every shift is still under its own - the sheet now opens on the exceptions and
     * puts the attended and the ahead behind one disclosure (his decision, 1 January), so the two groups are read
     * after opening it. The case this check has always covered is kept whole: the X reads as the two shifts it is
     * worth, and a shift still ahead is listed as ahead and never as attended.
     */
    @Test public void everyGroupIsNamedAndEachShiftIsUnderItsOwn() {
        MainActivity a = app();
        a.numberDetail(0);
        AlertDialog d = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the sheet opened", d);
        // the disclosure: the attended and the ahead groups are behind it now
        TextView show = null;
        for (View v : all(d.getWindow().getDecorView()))
            if (v instanceof TextView && Loc.s(R.string.num_detail_show_all).contentEquals(((TextView) v).getText()))
                show = (TextView) v;
        assertNotNull("the sheet offers the rest of the detail", show);
        show.performClick();
        List<String> t = new ArrayList<>();
        texts(d.getWindow().getDecorView(), t);
        String head = Loc.s(R.string.num_detail_attended), mid = Loc.s(R.string.num_detail_ahead),
                leave = Loc.s(R.string.num_detail_leave);
        int iHead = t.indexOf(head), iMid = t.indexOf(mid), iLeave = t.indexOf(leave);
        assertTrue("the attended group is named: " + t, iHead >= 0);
        assertTrue("so is the one still ahead: " + t, iMid > iHead);
        assertTrue("and the leave group is named above them: " + t, iLeave >= 0 && iLeave < iHead);
        // the X he worked is in the first group, with its worth: two shifts at a twelve hour hospital
        boolean xLine = false;
        for (int i = iHead; i < iMid; i++)
            if (t.get(i).contains(MainActivity.KIND_NAME[2]) && t.get(i).contains(DataLayer.shiftsCount(2))) xLine = true;
        assertTrue("an X reads as the two shifts it is worth: " + t.subList(iHead, Math.min(t.size(), iMid)), xLine);
        // the shift still ahead is in the middle group and not in the first
        boolean aheadInFirst = false, aheadInMiddle = false;
        for (int i = iHead; i < iMid; i++) if (t.get(i).contains(MainActivity.KIND_NAME[0])) aheadInFirst = true;
        for (int i = iMid; i < t.size(); i++) if (t.get(i).contains(MainActivity.KIND_NAME[0])) aheadInMiddle = true;
        assertTrue("a shift still ahead is listed as ahead", aheadInMiddle);
        assertTrue("and never as attended", !aheadInFirst);
    }

    private static List<View> all(View v) {
        List<View> out = new ArrayList<>();
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(all(g.getChildAt(i)));
        }
        return out;
    }
}
