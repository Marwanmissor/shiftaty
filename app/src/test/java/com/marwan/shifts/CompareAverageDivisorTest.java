package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Each record's average divides by the cycles that record itself worked. The card counted a cycle for every hospital
 * the moment any hospital had shifts in it, so a place that worked one of two cycles had its total halved: Air Force
 * read 10.5 with 21 in this cycle, while Sednaoui, working both, read its true average (video 4, item 1).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CompareAverageDivisorTest {

    static List<String> texts(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(texts(((ViewGroup) v).getChildAt(i)));
        return out;
    }

    @Test public void aRecordWorkingOneOfTwoCyclesIsNotHalved() {
        MainActivity a = Beta1CountingTest.install("0");
        int t = a.addTrack(0);
        assertTrue("the fixture needs a second record", t > 0);
        // clear both cycles, then give the hospital shifts in both and the track a single shift in this one
        for (int off = -1; off <= 0; off++) {
            Calendar c = PeriodCalc.start(a.today(), a.startDay(), off);
            Calendar end = PeriodCalc.end(c);
            while (!c.after(end)) { a.db().putRaw("d_" + a.key(c), ""); c.add(Calendar.DAY_OF_MONTH, 1); }
        }
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), 0);
        a.db().putRaw("d_" + a.key(ps), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        Calendar ps2 = (Calendar) ps.clone();
        ps2.add(Calendar.DAY_OF_MONTH, 1);
        a.db().putRaw("d_" + a.key(ps2), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        Calendar prev = PeriodCalc.start(a.today(), a.startDay(), -1);
        a.db().putRaw("d_" + a.key(prev), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        Calendar prev2 = (Calendar) prev.clone();
        prev2.add(Calendar.DAY_OF_MONTH, 1);
        a.db().putRaw("d_" + a.key(prev2), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        a.db().putRaw("d_" + a.key(ps2), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}, {0, t, 0, 0}})));
        a.hidsC = null;
        View card = a.ex.compareCard();
        assertNotNull("the card is shown", card);
        String track = a.hospName(t);
        String line = null;
        for (String s : texts(card)) if (s.startsWith(track)) line = s;
        assertNotNull("the track has its own line", line);
        assertTrue("the card says the figure is averaged over the cycles that place worked",
                texts(card).contains(Loc.s(R.string.cmp_thin)));
        assertTrue("one shift in one cycle averages one, not a half: " + line,
                line.contains("١") && !line.contains("٠٫٥") && !line.contains("0.5"));
    }
}
