package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The comparison card's caption has to name the cycle its figures come from. At the start of a new cycle this one
 * carries no shifts and the previous one does, so the card counted one cycle with shifts and printed the previous
 * cycle's figures under «شيفتات الدورة دي» for the first days of every cycle.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CompareCycleCaptionTest {

    private MainActivity a;

    /**
     * One still date, mid-month. The check is about the first days of a cycle, and on the 1st of a month whose period
     * starts on the 1st the cycle has no day behind it at all, so the card it draws is not the card it means to test.
     * Green on 31 December, red on 1 January, with nothing changed in the app.
     */
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }
    @org.junit.After public void realClockAgain() { TestClock.real(); }

    @Before public void fresh() {
        // the two checks below disagree about what the month holds: one wants this cycle empty and the other fills
        // it, and a month left behind by the first made the second's card say «متوسط على مدى دورتين». The file is
        // wiped here, so neither can be handed the other's shifts whatever order they run in
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0")
                .putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>(), false); c.add(Calendar.DAY_OF_MONTH, 1); }
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    /** Three day shifts at the hospital, on the first three days of the period that starts at {@code ps}. */
    private void workThreeDays(Calendar ps) {
        Calendar d = (Calendar) ps.clone();
        for (int i = 0; i < 3; i++) {
            String k = a.key(d);
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, 0);
            a.saveShifts(k, l);
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    @Test public void atTheStartOfACycleTheCaptionNamesTheCycleItCounts() {
        Calendar prev = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        workThreeDays(prev);
        assertTrue("this cycle is empty", a.shiftsOn(a.key(a.today())).isEmpty());
        View card = a.ex.compareCard();
        assertNotNull("the card has something to say about the previous cycle", card);
        List<String> t = new ArrayList<>();
        texts(card, t);
        assertTrue("the caption says the previous cycle: " + t, t.contains(Loc.s(R.string.cmp_cycle_prev)));
        assertFalse("and never calls those figures this cycle's: " + t, t.contains(Loc.s(R.string.s302)));
        assertTrue("the figures are there under it", t.toString().contains(a.hospName(0)));
    }

    @Test public void inACycleWithShiftsTheCaptionSaysThisCycle() {
        workThreeDays((Calendar) a.periodStart().clone());
        View card = a.ex.compareCard();
        assertNotNull(card);
        List<String> t = new ArrayList<>();
        texts(card, t);
        assertTrue("the caption is this cycle: " + t, t.contains(Loc.s(R.string.s302)));
        assertFalse(t.contains(Loc.s(R.string.cmp_cycle_prev)));
    }
}
