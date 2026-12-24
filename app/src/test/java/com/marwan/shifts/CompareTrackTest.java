package com.marwan.shifts;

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
import static org.junit.Assert.*;

/**
 * The comparison card prints one line per record, and a hospital and its second track count apart (reviewer H2, and
 * his decision of 23 December).
 *
 * This test was written for the older rule, where the card folded a track's shifts into its hospital's line: it asked
 * for one line reading three, and the card prints the hospital's own one and the track's own two. It was left behind
 * when H2 changed the card, which is my miss and not a defect in the card.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CompareTrackTest {

    static List<String> texts(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(texts(((ViewGroup) v).getChildAt(i)));
        return out;
    }

    @Test public void thePlaceAndItsTrackAreCountedApart() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", 12).putString("rate_0", "500").commit();
        a.setPayType(0, DataLayer.PAY_SHIFT);
        int t = a.addTrack(0);
        assertTrue("the fixture needs a track", t > 0);
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        a.db().putRaw("d_" + a.key(a.periodStart()), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        Calendar d2 = (Calendar) a.periodStart().clone();
        d2.add(Calendar.DAY_OF_MONTH, 1);
        a.db().putRaw("d_" + a.key(d2), ShiftStore.encode(Arrays.asList(new int[][]{{0, t, 0, 0}})));
        Calendar d3 = (Calendar) a.periodStart().clone();
        d3.add(Calendar.DAY_OF_MONTH, 2);
        a.db().putRaw("d_" + a.key(d3), ShiftStore.encode(Arrays.asList(new int[][]{{1, t, 0, 0}})));
        View card = new Extras(a).compareCard();
        assertNotNull(card);
        String hospital = a.hospName(0), track = a.hospName(t);
        assertNotEquals("the two records read as two names", hospital, track);
        String hLine = null, tLine = null;
        for (String s : texts(card)) {
            if (s.startsWith(hospital)) hLine = s;
            else if (s.startsWith(track)) tLine = s;
        }
        assertNotNull("the hospital has its own line", hLine);
        assertNotNull("and the track has its own", tLine);
        assertTrue("one shift at the hospital is printed as one: " + hLine, hLine.contains("١") || hLine.contains("1"));
        assertTrue("and the track's two as two: " + tLine, tLine.contains("٢") || tLine.contains("2"));
        for (String s : texts(card))
            assertFalse("no line adds the two together: " + s, s.contains("٣") || s.contains(" 3"));
    }
}
