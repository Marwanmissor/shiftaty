package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;

/**
 * Muse's finding: the Insights shift-type lines looped every record, under a comment that says one line per hospital,
 * so a hospital with a second track was listed twice. The block above it already loops hospitals.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class InsightsTrackLineTest {

    private static void collect(View v, String prefix, ArrayList<String> out) {
        if (v instanceof TextView) {
            String t = ((TextView) v).getText().toString();
            if (t.startsWith(prefix)) out.add(t);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), prefix, out);
        }
    }

    @Test public void aHospitalWithATrackIsListedOnce() {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        a.sp.edit().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        int track = a.addTrack(0);
        assertTrue("the track was added", track >= 0);
        Calendar c = (Calendar) a.periodStart().clone();
        String k = a.key(c);
        java.util.List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, track);
        a.saveShifts(k, l);
        a.tab = 2;
        a.render();
        String prefix = a.hospName(0) + ":";
        ArrayList<String> lines = new ArrayList<>();
        collect(a.getWindow().getDecorView(), prefix, lines);
        assertEquals("one line for the hospital, not one per record: " + lines, 1, lines.size());
        assertTrue("the track's shift is on the hospital's line: " + lines, lines.get(0).contains("\u0661"));
    }
}
