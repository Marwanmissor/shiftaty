package com.marwan.shifts;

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

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * A combo shift ends on the clock at its own start, so the roster row in Settings read "08:00 to 08:00": a shift of
 * no length. The Today screen has carried the plus-one for exactly this since it was written; Settings now says it
 * too, and the row must not lose it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ComboEndMarkerTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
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

    /** The day sheet's own time row carries the same marker: it printed «٠٨:٠٠ – ٠٨:٠٠» for X. */
    @Test public void theDaySheetsTimeRowSaysItToo() {
        java.util.Calendar day = (java.util.Calendar) a.periodStart().clone();
        String k = a.key(day);
        a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
        a.saveShifts(k, new java.util.ArrayList<int[]>());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 2, 0);   // X, 08:00 to 08:00 the next morning
        a.saveShifts(k, l);
        a.render();
        a.dayDialog(day);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.app.AlertDialog dlg = null;
        for (android.app.Dialog d : org.robolectric.shadows.ShadowDialog.getShownDialogs())
            if (d instanceof android.app.AlertDialog) dlg = (android.app.AlertDialog) d;
        if (dlg == null) throw new AssertionError("the day sheet did not open");
        List<String> t = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), t);
        String plus = Loc.rtl ? "+" + MainActivity.ar(1) : "+1";
        assertTrue("the sheet's time row carries the plus-one: " + t, t.toString().contains(plus));
    }

    @Test public void aComboRowSaysItRunsIntoTheNextDay() {
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_ROSTER;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        List<String> t = new ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        String plus = Loc.rtl ? "+" + MainActivity.ar(1) : "+1";
        assertTrue("the combo row carries the plus-one: " + t, t.contains(plus));
        // and a combo really does end at its own start on the clock, which is why it needs the marker at all
        int ac = -1;
        for (int k = 0; k < MainActivity.KIND_NAME.length; k++)
            if (ShiftStore.END_MIN[k] >= 1440) { ac = k; break; }
        assertTrue("a combo kind exists", ac >= 0);
        assertTrue("and it is marked as crossing midnight", TodayScreen.crossesMidnight(ac));
    }
}
