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
import java.util.List;

/**
 * The run of days that closed without lateness (his list of 24 December, item 3).
 *
 * The attendance record already holds every shift's mark, so the run is a reading of it: consecutive days, back from
 * today, that hold an attended shift and none that is late. A late day ends it, a day still unmarked ends it, and a
 * day he did not work ends it - a leave day is not a day that closed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class StreakLineTest {

    /**
     * The clock is pinned to the evening of today. A shift that has not begun yet is not a day closed - that is the
     * app's rule - so a test that marks today with an eight o'clock shift passes in the evening and fails at seven in
     * the morning, which is exactly what happened on CI.
     */
    private static MainActivity app() {
        Calendar evening = Calendar.getInstance();
        evening.set(Calendar.HOUR_OF_DAY, 23);
        evening.set(Calendar.MINUTE, 0);
        PeriodAgg.NOW = evening.getTimeInMillis();
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        return a;
    }

    @org.junit.After public void realClock() { PeriodAgg.NOW = 0; }

    private static String dayKey(MainActivity a, int back) {
        Calendar c = (Calendar) a.today().clone();
        c.add(Calendar.DAY_OF_MONTH, -back);
        return a.key(c);
    }

    /** one attended shift on a day, with the mark he would have given it */
    private static void mark(MainActivity a, int back, int status) {
        String k = dayKey(a, back);
        List<int[]> l = new ArrayList<>();
        l.add(ShiftStore.withAnswer(new int[]{0, 0, status}, true));
        a.saveShifts(k, l);
    }

    @Test public void threeClosedDaysInARowCountThree() {
        MainActivity a = app();
        mark(a, 0, ShiftStore.ST_EARLY);
        mark(a, 1, 0);
        mark(a, 2, ShiftStore.ST_EARLY | ShiftStore.ST_DEDUCT);
        mark(a, 3, ShiftStore.ST_LATE);
        assertEquals("three days closed without lateness", 3, a.lateFreeStreak());
    }

    @Test public void aLateDayEndsTheRun() {
        MainActivity a = app();
        mark(a, 0, ShiftStore.ST_LATE);
        assertEquals("the run stops at the late day", 0, a.lateFreeStreak());
    }

    @Test public void anUnmarkedDayEndsTheRun() {
        MainActivity a = app();
        mark(a, 0, ShiftStore.ST_EARLY);
        String open = dayKey(a, 1);
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{0, 0, 0});          // attended, but he has not said how it went
        a.saveShifts(open, l);
        mark(a, 2, ShiftStore.ST_EARLY);
        assertEquals("an open day is not a closed one", 1, a.lateFreeStreak());
    }

    @Test public void aDayHeDidNotWorkEndsTheRun() {
        MainActivity a = app();
        mark(a, 0, ShiftStore.ST_EARLY);
        mark(a, 2, ShiftStore.ST_EARLY);
        // day 1 has nothing at all
        assertEquals("the run does not jump a day off", 1, a.lateFreeStreak());
    }

    @Test public void theStatisticsShowTheLine() {
        MainActivity a = app();
        mark(a, 0, ShiftStore.ST_EARLY);
        mark(a, 1, ShiftStore.ST_EARLY);
        a.tab = 2;
        a.render();
        List<String> t = new ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        String want = Loc.f(R.string.streak_line, MainActivity.ar(2));
        boolean found = false;
        for (String s : t) if (s.equals(want)) found = true;
        assertTrue("the statistics carry «" + want + "»: " + t, found);
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }
}
