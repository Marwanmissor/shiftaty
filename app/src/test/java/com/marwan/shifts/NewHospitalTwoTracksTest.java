package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * A hospital he adds with the two-track switch on is saved as two records.
 *
 * The editor created the second record before the hospital itself existed, and a track cannot hang under a hospital
 * that is not in the roster: the switch flipped, the save went through, and the second record was silently missing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NewHospitalTwoTracksTest {

    @Test public void aNewHospitalSavedWithTwoTracksHasTwoRecords() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        a.hidsC = null;

        AlertDialog d = new SettingsScreen(a).editHospital(1);
        View root = d.getWindow().getDecorView();
        List<EditText> fs = new ArrayList<>();
        fields(root, fs);
        assertTrue("the editor has its name field", fs.size() > 0);
        fs.get(0).setText("مستشفى ب");

        View sw = tagged(root, UiKit.TAG_SWITCH);
        assertTrue("the two-track switch is on the page", sw != null);
        ((View) sw.getParent()).performClick();

        View save = textView(root, Loc.s(R.string.s27));
        assertTrue("the editor has its Save", save != null);
        save.performClick();

        // the hospital that was already there, the new one, and its second record
        assertEquals("the hospital and its second record: " + a.hids(), 3, a.hids().size());
        assertTrue("the second record hangs under the hospital: " + a.hids(), a.trackOf(1) >= 0);
    }

    static void fields(View v, List<EditText> out) {
        if (v instanceof EditText) out.add((EditText) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) fields(g.getChildAt(i), out);
        }
    }

    static View textView(View v, String text) {
        if (v instanceof android.widget.TextView && text.contentEquals(((android.widget.TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = textView(g.getChildAt(i), text);
                if (f != null) return f;
            }
        }
        return null;
    }

    static View tagged(View v, String tag) {
        if (tag.equals(v.getTag())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = tagged(g.getChildAt(i), tag);
                if (f != null) return f;
            }
        }
        return null;
    }
}
