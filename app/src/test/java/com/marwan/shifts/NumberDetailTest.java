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
 * The number-detail sheet: the days behind a figure, the shifts that count, and the ones left out and why. He asked
 * for it because a number he cannot trace is a number he has to take on trust.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NumberDetailTest {

    private MainActivity a;
    private Calendar first;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        first = (Calendar) a.periodStart().clone();
        worked(0, 0);
        worked(1, ShiftStore.ST_LEAVE);
        worked(2, ShiftStore.ST_ABSENT);
    }

    private void worked(int dayOffset, int status) {
        Calendar d = (Calendar) first.clone();
        d.add(Calendar.DAY_OF_MONTH, dayOffset);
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

    private static String joined(List<String> t) { return String.join(" | ", t); }

    @Test public void theSheetNamesTheDaysAndWhatWasLeftOut() {
        a.numberDetail(0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the sheet opened", dlg);
        List<String> t = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), t);
        assertTrue("it says what it counts", t.contains(Loc.s(R.string.num_detail_counted)));
        assertTrue("and what it leaves out", t.contains(Loc.s(R.string.num_detail_removed)));
        assertTrue("the leave day is named as left out: " + t, joined(t).contains(Loc.s(R.string.st_leave)));
        assertTrue("and the absence: " + t, joined(t).contains(Loc.s(R.string.st_absent)));
        assertTrue("the hospital is named", t.contains("صيدناوي"));
    }
}
