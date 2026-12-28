package com.marwan.shifts;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * «تفاصيل الدورة» was emptied when its figures moved into the cards around it, but the card itself stayed: a blank
 * slab between the weekly bars and the attendance log, on every render of the tab. A screenshot test could not see it
 * because it only collects text. This walks the column instead, and checks the counts the block used to carry are
 * still on the screen. Synthetic hospitals only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class InsightsCardTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }


    static LinearLayout insights() {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htu_1", 12).putString("rate", "400").commit();
        // a month with one shift in it: an empty period draws the empty state and returns before the cards
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(java.util.Calendar.DAY_OF_MONTH, 1); }
        a.db().putRaw("d_" + a.key(a.periodStart()), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        LinearLayout root = new LinearLayout(a);
        new InsightsScreen(a).build(root);
        return root;
    }

    static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test public void noCardOnTheTabIsEmpty() {
        LinearLayout root = insights();
        assertTrue("the tab has cards at all", root.getChildCount() > 0);
        for (int i = 0; i < root.getChildCount(); i++) {
            View ch = root.getChildAt(i);
            if (!(ch instanceof LinearLayout)) continue;
            assertTrue("card " + i + " of the insights tab is an empty slab",
                    ((LinearLayout) ch).getChildCount() > 0);
        }
    }

    /**
     * The type counts are one line per hospital now, each naming only the kinds that hospital has: the summed line
     * they replaced added every hospital together and counted A and B as D.
     */
    @Test public void theTypeCountsArePrintedPerHospital() {
        List<TextView> t = new ArrayList<>();
        collect(insights(), t);
        boolean found = false;
        for (TextView v : t) {
            String x = String.valueOf(v.getText());
            if (x.startsWith("مستشفى أ") && x.contains("D ")) found = true;
        }
        assertTrue("the hospital's own line names its own kinds: " + t, found);
    }

    /**
     * A rostered day still ahead is not a shift he worked. The type counts took every rostered shift in the period,
     * so a month he had only partly lived through already showed the whole month's types.
     */
    /** The clock this test runs at: an hour of today, so the card is checked at a fixed instant, not at whatever
     *  hour the suite happens to reach it. The rule it checks is the shift's start, and before this it was the wall
     *  clock: the case passed between 08:00 and midnight and failed on every run made in the small hours. */
    static long at(MainActivity a, int hour) {
        java.util.Calendar c = (java.util.Calendar) a.today().clone();
        c.set(java.util.Calendar.HOUR_OF_DAY, hour);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Today carrying a day shift, and tomorrow carrying a night: the two sides of the begun rule. */
    static MainActivity begunFixture() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", 12).commit();
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(java.util.Calendar.DAY_OF_MONTH, 1); }
        // today, which has come, and a day after today, which has not
        a.db().putRaw("d_" + a.key(a.today()), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        java.util.Calendar later = (java.util.Calendar) a.today().clone();
        later.add(java.util.Calendar.DAY_OF_MONTH, 1);
        // the case needs a day after today inside this period. On the period's last day there is none, and the old
        // fixture then put the night on today and asserted it was still ahead, which failed on that one day a period
        // rather than passing on nothing: the case is skipped and says so, instead of claiming a fixture it does not have
        org.junit.Assume.assumeTrue("today is the last day of the period, so this period has no day still ahead",
                later.after(a.today()));
        a.db().putRaw("d_" + a.key(later), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{1, 0, 0, 0}})));
        assertTrue("the fixture put a night on a day that has not come: " + a.key(later),
                later.after(a.today()));
        return a;
    }

    @org.junit.After public void realClock() { PeriodAgg.NOW = 0; }

    @Test public void aDayStillAheadIsNotCountedAsWorked() {
        MainActivity a = begunFixture();
        // noon: today's 08:00 day shift has begun, tomorrow's night has not
        PeriodAgg.NOW = at(a, 12);
        Extras.St s = a.ex.stats();
        assertEquals("today's day shift is counted", 1, s.dayC);
        assertEquals("the night still ahead is not", 0, s.nightC);
    }

    @Test public void todaysShiftBeforeItsStartIsNotCounted() {
        MainActivity a = begunFixture();
        // an hour before the day shift starts: the same roster, the other side of the rule
        PeriodAgg.NOW = at(a, 7);
        Extras.St s = a.ex.stats();
        assertEquals("a day shift that has not begun is not work he has done", 0, s.dayC);
        assertEquals("and the night still ahead is not either", 0, s.nightC);
    }
}
