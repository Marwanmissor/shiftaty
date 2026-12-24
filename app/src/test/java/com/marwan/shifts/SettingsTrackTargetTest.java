package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * Both targets sit on the hospital's page (reviewer M3).
 *
 * Settings edited only the hospital's target. The track's was reachable by tapping the track's line on Today or
 * Statistics, so a hospital that read short beside a track he had never opened was a figure with no visible cause.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SettingsTrackTargetTest {

    static MainActivity withTrack() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى أ")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("hp1", 0)
                .putString("tn0", "أول").putString("tn1", "تاني").commit();
        a.hidsC = null;
        return a;
    }

    static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    static void fields(View v, List<EditText> out) {
        if (v instanceof EditText) out.add((EditText) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) fields(g.getChildAt(i), out);
        }
    }

    @Test public void theTracksTargetIsOnTheHospitalsPage() {
        MainActivity a = withTrack();
        assertTrue("the fixture really has a track", a.trackOf(0) == 1);
        AlertDialog d = new SettingsScreen(a).editHospital(0);
        assertNotNull("the hospital editor opened", d);
        List<String> t = new ArrayList<>();
        texts(d.getWindow().getDecorView(), t);
        String all = String.join("\n", t);
        assertTrue("the page names the track's target: " + all, all.contains(Loc.s(R.string.track_target)));
        // and the field for it is there, beside the two names and the hospital's own target
        List<EditText> fs = new ArrayList<>();
        fields(d.getWindow().getDecorView(), fs);
        assertTrue("the hospital's target, the two track names and the track's target: " + fs.size(), fs.size() >= 4);
    }
}
