package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The shift calculator lists the second track too (reviewer low list).
 *
 * It walked the hospitals, so a hospital with a second track showed one line and the track's own coverage - which the
 * rest of the app counts apart - was missing from the list he opened to read.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CalcTrackLineTest {

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    @Test public void theTrackHasItsOwnLine() {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        a.sp.edit().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        int track = a.addTrack(0);
        assertTrue("the track was added", track >= 0);
        LinearLayout box = a.dialogBox();
        new Extras(a).calcInto(box, null);
        List<String> all = new ArrayList<>();
        texts(box, all);
        String hospitalLine = "● " + a.hospName(0), trackLine = "● " + a.hospName(track);
        assertTrue("the two records read as two names: " + hospitalLine + " / " + trackLine,
                !hospitalLine.equals(trackLine));
        assertTrue("the hospital has its line: " + all, all.contains(hospitalLine));
        assertTrue("and the track has its own: " + all, all.contains(trackLine));
    }
}
