package com.marwan.shifts;

import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * R-44 and R-45: the rest, night-run and weekly-limit warnings reach the Statistics screen, and the rest chip is
 * decided by the same analysis as the warning card instead of an average of the gaps. Synthetic data only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WarningsScreenTest {

    static MainActivity statistics() {
        MainActivity a = ShotTest.open("ar", 1, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").commit();
        a.hidsC = null;
        // the roster database lives in the app's files and outlives one test, so the period starts empty: the
        // day before it too, which the rest analysis reads for a night running into it
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, -1);
        Calendar end = a.periodEnd();
        end.add(Calendar.DAY_OF_MONTH, 1);
        while (!c.after(end)) { a.saveShifts(MainActivity.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        return a;
    }

    /** The first days of the period on screen, so every shift is inside it. */
    static void shift(MainActivity a, int dayOffset, int kind, int hosp) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, dayOffset);
        String k = MainActivity.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        a.putShift(k, l, kind, hosp);
        a.saveShifts(k, l);
    }

    static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    /** Everything the Statistics screen says, as one string, after the screen has been built and laid out. */
    static String shown(MainActivity a) {
        a.tab = MainActivity.TAB_STATS;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        StringBuilder sb = new StringBuilder();
        List<View> all = new ArrayList<>();
        collect(a.getWindow().getDecorView(), all);
        for (View v : all) if (v instanceof TextView && ((TextView) v).getText() != null) sb.append(((TextView) v).getText()).append('\n');
        return sb.toString();
    }

    /** Four nights in a row is a warning on the screen; a month of ordinary days is not. */
    @Test public void fourNightsInARowReachTheScreenAndAnOrdinaryMonthStaysQuiet() {
        MainActivity quiet = statistics();
        shift(quiet, 2, 0, 0);
        shift(quiet, 6, 0, 0);
        String q = shown(quiet);
        assertFalse("no warning card for two day shifts apart: " + q, q.contains("⚠"));

        MainActivity a = statistics();
        for (int d = 3; d < 7; d++) shift(a, d, 1, 0);   // four nights running
        String s = shown(a);
        assertTrue("the night-run warning is on the screen: " + s, s.contains("⚠"));
        assertTrue("it says four nights: " + s, s.contains(MainActivity.ar(4)));
    }

    /**
     * R-45: one shift is safe, not «مشدود»; a night and the day shift straight after it is tight. The old average
     * said the opposite in both cases.
     */
    @Test public void theRestChipReadsTheRealCheckNotAnAverage() {
        MainActivity one = statistics();
        shift(one, 4, 0, 0);
        String s1 = shown(one);
        assertTrue("one shift has nothing tight about it: " + s1, s1.contains(Loc.s(R.string.stat_safe)));
        assertFalse(s1.contains(Loc.s(R.string.stat_tight)));

        MainActivity tight = statistics();
        shift(tight, 4, 1, 0);    // a night, ending 08:00 the next morning
        shift(tight, 5, 0, 0);    // a day shift right after it
        String s2 = shown(tight);
        assertTrue("a night then a day is tight: " + s2, s2.contains(Loc.s(R.string.stat_tight)));
    }

    /** R-11 with R-44: the weekly limit warns per hospital, and only for a hospital that is over its own limit. */
    @Test public void theWeeklyLimitWarnsPerHospitalOnlyWhenItIsOver() {
        MainActivity a = statistics();
        a.setWeekLimit(2);
        Calendar ws = (Calendar) a.periodStart().clone();
        ws.add(Calendar.DAY_OF_MONTH, -((ws.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7));
        int[][] hours = new int[1][DataLayer.MAX_IDS];
        hours[0][0] = 24;   // two shifts at a twelve-hour hospital: exactly its own limit
        assertEquals("two of two is inside", -1, Extras.overWeekLimit(a, hours[0]));
        hours[0][0] = 36;   // three
        assertEquals("three of two is over, and it is this hospital", 0, Extras.overWeekLimit(a, hours[0]));
    }
}
