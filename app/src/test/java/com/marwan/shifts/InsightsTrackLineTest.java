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
 * The Insights shift-type block prints one line per record, and a hospital and its second track count apart (his
 * decision of 23 December, and what H1 and H2 were built to).
 *
 * This test asked for the older rule: one folded line for the hospital carrying the track's shift. It was left behind
 * when the block moved to one line per record. The track's own line carries its own shift, and a record with nothing
 * rostered in the period gets no line at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class InsightsTrackLineTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }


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
        // the two records read as two names, and only the one that has a shift in the period gets a line
        String hospitalPrefix = a.hospName(0) + ":", trackPrefix = a.hospName(track) + ":";
        assertTrue("the two records read as two names", !hospitalPrefix.equals(trackPrefix));
        ArrayList<String> trackLines = new ArrayList<>();
        collect(a.getWindow().getDecorView(), trackPrefix, trackLines);
        assertEquals("the track's own line, once: " + trackLines, 1, trackLines.size());
        assertTrue("carrying the track's own shift: " + trackLines, trackLines.get(0).contains("\u0661"));
        ArrayList<String> hospitalLines = new ArrayList<>();
        collect(a.getWindow().getDecorView(), hospitalPrefix, hospitalLines);
        // the track's line starts with the hospital's name too, so the hospital's own line is the one that is not it
        int own = 0;
        for (String s : hospitalLines) if (!s.startsWith(trackPrefix)) own++;
        assertEquals("and the hospital, which has nothing rostered this period, gets no line of its own: " + hospitalLines,
                0, own);
    }
}
