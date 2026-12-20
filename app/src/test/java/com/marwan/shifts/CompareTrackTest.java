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
 * The comparison card's figure for a place, when the place has a second track carrying more shifts than the hospital
 * itself. The line is one per place and folds the tracks in, so the array it reads has to hold every record.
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

    @Test public void thePlaceLineCountsItsTracksShifts() {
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
        String name = a.hospName(0);
        String line = null;
        for (String s : texts(card)) if (s.startsWith(name)) { line = s; break; }
        assertNotNull("the place has a line", line);
        assertTrue("one shift at the hospital and two on its track make three, printed: " + line,
                line.trim().endsWith(" 3") || line.trim().endsWith(" ٣"));
    }
}
