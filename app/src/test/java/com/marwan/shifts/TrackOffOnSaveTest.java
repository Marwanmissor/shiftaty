package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * Turning a second track off moves nothing until Save (reviewer M4).
 *
 * The switch used to move every shift of the track onto the hospital and delete the record the moment it was turned
 * off, so backing out of the page left the roster changed with no Save behind it, and nothing on the page said the
 * roster had already moved.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TrackOffOnSaveTest {

    private static MainActivity withTrackAndShift() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى أ")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("hp1", 0)
                .putString("tn0", "أول").putString("tn1", "تاني").commit();
        a.hidsC = null;
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
        return a;
    }

    /**
     * The switch itself, found the way every other check finds it: the control carries the switch's tag on the track it
     * draws, and the box that holds it is what he taps. The helper used to match the old pill's shape, two children in
     * a clickable frame, which the one switch no longer has.
     */
    private static View pill(View v) {
        if (UiKit.TAG_SWITCH.equals(v.getTag()) && v.getParent() instanceof View) return (View) v.getParent();
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = pill(g.getChildAt(i));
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

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    private static int hospitalOf(MainActivity a, String k) {
        List<int[]> rows = a.shiftsOn(k);
        for (int[] x : rows) if (!a.off(x[0])) return x[1];
        return -99;
    }

    @Test public void turningTheTrackOffMovesItsShiftsOnlyWhenSaveIsPressed() {
        MainActivity a = withTrackAndShift();
        String k = a.key(a.today());
        assertEquals("the fixture really has a track", 1, a.trackOf(0));
        assertEquals("and a shift filed under it", 1, hospitalOf(a, k));

        AlertDialog d = new SettingsScreen(a).editHospital(0);
        assertNotNull("the hospital editor opened", d);
        View sw = pill(d.getWindow().getDecorView());
        assertNotNull("the two-tracks switch is on the page", sw);
        sw.performClick();

        AlertDialog ask = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("turning the track off asks first", ask);
        // the question is drawn by Dlg, which builds its own two buttons instead of the platform's: the click has
        // to land on the button the page draws, and the platform's positive button is not it
        TextView yes = button(ask.getWindow().getDecorView(), Loc.s(R.string.s55));
        assertNotNull("the question has its confirm button", yes);
        yes.performClick();
        // the dialog's buttons hand their click to the main looper, so it is drained before anything is read back
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        // nothing has moved yet: the choice is held until Save
        assertEquals("the record is still there before Save", 1, a.trackOf(0));
        assertTrue("the shift is still on the track before Save", a.hids().contains(1));
        assertEquals("and the shift has not moved", 1, hospitalOf(a, k));

        TextView save = button(d.getWindow().getDecorView(), Loc.s(R.string.s27));
        assertNotNull("the Save button is on the page", save);
        save.performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        assertEquals("Save is what removes the record", -1, a.trackOf(0));
        assertFalse("the track is gone from the roster", a.hids().contains(1));
        assertEquals("and its shift has moved to the hospital", 0, hospitalOf(a, k));
    }
}
