package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The day card says what clashes, not that something clashes (the fifth review, item 6).
 *
 * Every result of clashesOn was printed as «شيفتين متداخلين في اليوم ده», including a shift at one hospital that
 * leaves too little time to reach the other one, which is a different finding with a different answer. The card
 * prints the same line the month prints, one per finding.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ClashCardLineTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hk0", 0)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hk1", 1)
                .putInt("travelgap", 45).commit();
        a.hidsC = null;
        return a;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void theCardPrintsTheRealFinding() {
        MainActivity a = open();
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.putShift(k, l, 1, 1);
        a.saveShifts(k, l);
        List<DataLayer.Clash> cs = a.clashesOn(k);
        assertFalse("the day has a finding to print", cs.isEmpty());
        String line = a.ex.clashLine(cs.get(0));
        a.tab = 0;
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofSeconds(2));
        List<String> shown = new ArrayList<>();
        texts(a.root, shown);
        boolean printed = false;
        int lines = 0;
        for (String t : shown) {
            if (t.contains(line)) printed = true;
            // a clash line names both hospitals; the card prints one per finding and nothing else like it
            if (t.contains("النور") && t.contains("الجوي") && t.startsWith("\u26A0")) lines++;
        }
        assertTrue("the card prints the finding: " + line + " in " + shown, printed);
        assertEquals("one line per finding, not one for all of them: " + shown, cs.size(), lines);
    }
}
