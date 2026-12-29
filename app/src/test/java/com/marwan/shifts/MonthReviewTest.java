package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The end-of-month review: it names what is still open - a shift nobody answered, a deduction with no reason - and
 * says when the last backup was made. It lists, it decides nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MonthReviewTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }


    private MainActivity a;
    private Calendar first;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        first = (Calendar) a.periodStart().clone();
    }

    private void day(int offset, int status) {
        Calendar d = (Calendar) first.clone();
        d.add(Calendar.DAY_OF_MONTH, offset);
        String k = a.key(d);
        a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] == 0) l.set(i, new int[]{0, 0, status, -1, 0});
        }
        a.saveShifts(k, l);
    }

    private List<String> open() {
        a.monthReview();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the review opened", dlg);
        List<String> t = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), t);
        return t;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    @Test public void itNamesTheOpenShiftsAndDeductions() {
        day(0, 0);                        // a shift nobody answered
        day(1, ShiftStore.ST_DEDUCT);     // a deduction with no reason written
        String all = String.join(" | ", open());
        assertTrue("the unanswered shift is named: " + all, all.contains("من غير رد"));
        assertTrue("the deduction with no reason is named: " + all, all.contains("من غير سبب"));
        assertTrue("the hospital is named", all.contains("صيدناوي"));
        assertTrue("and the backup state is said", all.contains("نسخة احتياطية"));
    }

    @Test public void anAnsweredMonthSaysNothingIsOpen() {
        day(0, ShiftStore.ST_EARLY);
        String all = String.join(" | ", open());
        assertTrue("nothing is open: " + all, all.contains(Loc.s(R.string.review_ok)));
    }

    /** The hour and the minute are both two digits: a backup at 9:05 read 9:5, which is a different time. */
    @Test public void theBackupTimePadsTheHourAndTheMinute() {
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.DECEMBER, 3, 9, 5, 0);
        c.set(Calendar.MILLISECOND, 0);
        String s = a.whenText(c.getTimeInMillis());
        assertTrue("padded: " + s, s.contains("٠٩:٠٥"));
    }
}
