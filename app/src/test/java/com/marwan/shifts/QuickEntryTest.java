package com.marwan.shifts;

import android.app.AlertDialog;
import android.view.View;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Item 5: an empty day opens the short sheet. The date is there, the hospital is the last one he picked, the eight
 * codes are buttons, Save writes what he chose, and nothing is written until he chooses and saves.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class QuickEntryTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("lasthosp", 1).commit();
        a.hidsC = null;
    }

    static AlertDialog last() {
        List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i) instanceof AlertDialog) return (AlertDialog) all.get(i);
        return null;
    }

    /** The first view carrying this text. Collected before any click: a click rebuilds the sheet under the walk. */
    static View find(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().equals(text)) return v;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = find(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    static void click(View root, String text) {
        View v = find(root, text);
        if (v != null) v.performClick();
    }

    static void dump(View v, int d) {
        if (v instanceof TextView) System.out.println("TV[" + d + "] '" + ((TextView) v).getText() + "' click=" + v.isClickable() + " alpha=" + v.getAlpha());
        if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) dump(g.getChildAt(i), d + 1); }
    }

    @Test public void nothingIsWrittenUntilHeChoosesAndSaves() {
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        a.quickEntry(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = last();
        assertNotNull("the short sheet opened", dlg);
        click(dlg.getWindow().getDecorView(), Loc.s(R.string.s23));   // Save with no code chosen
        assertEquals("nothing on the day", 0, a.shiftsOn(k).size());
    }

    @Test public void theCodeHeTapsIsWhatIsSavedAtTheLastHospital() {
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        a.quickEntry(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = last();
        click(dlg.getWindow().getDecorView(), a.KIND_NAME[1]);        // the night
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog after = last();
        click(after.getWindow().getDecorView(), Loc.s(R.string.s23));
        List<int[]> l = a.shiftsOn(k);
        System.out.println("DBG day=" + a.db().getRaw("d_" + k) + " l=" + l.size());
        assertEquals("one shift on the day", 1, l.size());
        assertEquals("the night", 1, l.get(0)[0]);
        assertEquals("at the hospital he picked last", 1, l.get(0)[1]);
    }

    /**
     * A hospital with a second track offers both in the short sheet, the way the day sheet does, so a shift cannot be
     * filed under the wrong track from here.
     */
    @Test public void aHospitalWithTwoTracksOffersBothOfThem() {
        int t = a.addTrack(0);
        assertTrue("the track exists", t > 0);
        a.sp.edit().putString("tn" + t, "\u0627\u0644\u062e\u0627\u0635 \u0628\u064a\u0627").putInt("lasthosp", 0).apply();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        a.quickEntry(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = last();
        assertNotNull("the short sheet opened", dlg);
        View root = dlg.getWindow().getDecorView();
        assertNotNull("the hospital itself is offered", find(root, a.trackName(0)));
        assertNotNull("and its second track beside it", find(root, a.trackName(t)));
    }

    @Test public void offNeedsNoHospital() {
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        a.quickEntry(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = last();
        click(dlg.getWindow().getDecorView(), a.KIND_NAME[3]);        // Off
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog after = last();
        click(after.getWindow().getDecorView(), Loc.s(R.string.s23));
        List<int[]> l = a.shiftsOn(k);
        assertEquals("the day is marked off", 1, l.size());
        assertTrue("and it is the off code", ShiftStore.off(l.get(0)[0]));
    }
}
