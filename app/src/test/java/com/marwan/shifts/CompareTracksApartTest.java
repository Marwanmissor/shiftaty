package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * The comparison card counts a track apart from its hospital (reviewer H2).
 *
 * It printed one line per hospital with its track added in, which contradicted his decision of 23 December that a
 * hospital and its second track count apart: the track's shifts were added into the hospital's figure and then
 * printed again on the track's own line.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CompareTracksApartTest {

    static MainActivity twoRecords(int hospitalShifts, int trackShifts) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى أ")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("hp1", 0).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < hospitalShifts; i++) {
            a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        for (int i = 0; i < trackShifts; i++) {
            a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 1, 0, -1})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        return a;
    }

    static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    @Test public void eachRecordAnswersForItself() {
        MainActivity a = twoRecords(4, 2);
        assertTrue("the fixture really has a track under the hospital", a.tracksOf(0).contains(1));
        View card = a.ex.compareCard();
        assertNotNull("the card is drawn when the period holds shifts", card);
        List<String> t = new ArrayList<>();
        texts(card, t);
        String all = String.join("\n", t);
        // the hospital's own four and the track's own two, each on its own line: neither figure is the sum
        assertTrue("the hospital's line: " + all, all.contains(a.hospName(0) + "  " + a.unitNum(4)));
        assertTrue("the track's line: " + all, all.contains(a.hospName(1) + "  " + a.unitNum(2)));
        assertFalse("and no line carries the two added: " + all, all.contains(a.hospName(0) + "  " + a.unitNum(6)));
    }

    @Test public void theTopRecordIsOneRecordNotASum() {
        MainActivity a = twoRecords(1, 5);
        View card = a.ex.compareCard();
        assertNotNull(card);
        List<String> t = new ArrayList<>();
        texts(card, t);
        String all = String.join("\n", t);
        // the track holds the most shifts, so the top line names the track rather than the hospital with it added
        assertTrue("the top record is the one holding them: " + all, all.contains(a.hospName(1)));
        assertFalse("and nothing is credited with six: " + all, all.contains(a.unitNum(6)));
    }
}
