package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The two lines at the foot of the calendar, as he asked for them: the month in work days and off days, and the copy
 * line that says plainly when there is nothing to copy.
 *
 * The first-run roster step draws the app's own calendar screen, so what it shows and what it leaves out is checked
 * here rather than by eye: the copy-last-month line belongs to the calendar screen inside the app, and the month line
 * belongs to the first run.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SetupRosterLinesTest {

    /** Each case starts from an empty roster: the database outlives a single test in this harness. */
    @org.junit.Before public void fresh() { RosterDb.reset(); }

    static List<String> texts(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(texts(((ViewGroup) v).getChildAt(i)));
        return out;
    }

    static List<String> screen(MainActivity a) {
        return texts(a.getWindow().getDecorView());
    }

    /** How many days the period on screen holds, so a 30-day month is not read as a 31-day one. */
    static int periodDays(MainActivity a) {
        int n = 0;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { n++; c.add(Calendar.DAY_OF_MONTH, 1); }
        return n;
    }

    /** A roster with exactly n shift days at hospital 0, starting on the first day of the period. */
    static void seed(MainActivity a, int n) {
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < n; i++) {
            String k = a.key(c);
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, 0);
            a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    static MainActivity setup(int n) throws Exception {
        MainActivity a = SetupShotTest.at(2, "ar", MainActivity.THEME_LIGHT);
        a.sp.edit().remove("hids").commit();
        // the roster the step is about to read, written before it is built
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور")
                .putInt("htu_0", 12).putInt("hc_0", MainActivity.PALETTE[0]).putInt("htl_0", 180).commit();
        a.hidsC = null;
        // the fixture opens the step with eight days already painted; this test paints its own month from empty
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        seed(a, n);
        a.setupPage = null;
        a.render();
        return a;
    }

    /**
     * «عندك الشهر ده ١٠ أيام شغل و ٢١ Off»: the month in the two things it holds. The work side carries the noun and
     * agrees with the count - ٠ يوم، يوم واحد، يومين، ١٠ أيام - and the off side is what is left of the month, so the
     * two figures always add up to it.
     */
    @Test public void theMonthReadsInWorkDaysAndOffDays() throws Exception {
        String[][] cases = {{"1", "يوم واحد"}, {"2", "يومين"}, {"8", "٨ أيام"}, {"10", "١٠ أيام"}};
        for (String[] c : cases) {
            int n = Integer.parseInt(c[0]);
            MainActivity a = setup(n);
            int total = periodDays(a);
            String want = "عندك الشهر ده " + c[1] + " شغل و " + Loc.num(total - n) + " Off";
            List<String> t = screen(a);
            assertTrue("the month line for " + n + " work days, in a " + total + " day month: " + t, t.contains(want));
            // the wording he asked to drop is gone from the screen, not only from one line
            for (String s : t) assertFalse("«متسجل من» is gone: " + s, s.contains("متسجل من"));
        }
    }

    /**
     * An empty month draws no line at all: he does not want to be told the roster is empty, and «٠ يوم شغل» draws a dot
     * where the count should be. The count arrives with the first day he paints.
     */
    @Test public void anEmptyMonthHasNoMonthLine() throws Exception {
        MainActivity a = setup(0);
        for (String s : screen(a))
            assertFalse("no month line while the month is empty: " + s, s.startsWith("عندك الشهر ده"));
    }

    /** The English side of the same line, so a language change cannot leave the first run with a sentence about "set". */
    @Test public void theEnglishMonthLineCountsTheSameDays() throws Exception {
        MainActivity a = SetupShotTest.at(2, "en", MainActivity.THEME_LIGHT);
        a.sp.edit().putString("hids", "0").putString("h0", "Nour").putInt("htu_0", 12).commit();
        a.hidsC = null;
        seed(a, 8);
        a.setupPage = null;
        a.render();
        int total = periodDays(a);
        String want = "This month: 8 days of work and " + (total - 8) + " off";
        assertTrue("the English month line: " + screen(a), screen(a).contains(want));
    }

    /** The copy-last-month line is not on the first run at all: there is no last month there to copy. */
    @Test public void theFirstRunHasNoCopyLastMonthLine() throws Exception {
        MainActivity a = setup(3);
        List<String> t = screen(a);
        assertFalse("no copy line on the roster step", t.contains(Loc.s(R.string.cal_copy_prev)));
        assertFalse("and no empty-copy line either", t.contains(Loc.s(R.string.cal_no_prev)));
    }

    /** On the calendar inside the app, the line says there is nothing to copy instead of sitting live and doing nothing. */
    @Test public void theCalendarSaysWhenThereIsNoLastMonth() throws Exception {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        a.tab = MainActivity.TAB_CAL;
        a.render();
        List<String> t = screen(a);
        assertTrue("an empty last month says so: " + t, t.contains(Loc.s(R.string.cal_no_prev)));
        assertFalse("and does not offer the copy", t.contains(Loc.s(R.string.cal_copy_prev)));
    }

    /** With a roster last month, the same place offers the copy again. */
    @Test public void theCalendarOffersTheCopyWhenLastMonthHasShifts() throws Exception {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        // a shift in the month before this one, on the same day number the copy walks
        // a day of last month that lands on a day of this month still to come: the copy cannot write a day already
        // gone by, so a shift on the first of last month would be nothing to copy and the line would be right to say so
        // the last week of last month, not one day: the copy only offers days of this period still ahead, and a
        // single seeded day is a weekday that may already have gone by today
        Calendar prev = PeriodCalc.end(PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1));
        for (int i = 0; i < 7; i++) {
            a.db().putRaw("d_" + MainActivity.key(prev), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}})));
            prev.add(Calendar.DAY_OF_MONTH, -1);
        }
        a.tab = MainActivity.TAB_CAL;
        a.render();
        List<String> t = screen(a);
        assertTrue("last month has a roster, so the copy is offered: " + t, t.contains(Loc.s(R.string.cal_copy_prev)));
        assertFalse("and the empty line is gone", t.contains(Loc.s(R.string.cal_no_prev)));
    }

    /** Tapping a day changes the two figures: the line is built from the roster, not from a count taken once. */
    @Test public void tappingADayMovesTheLine() throws Exception {
        MainActivity a = setup(0);
        int total = periodDays(a);
        for (String s : screen(a))
            assertFalse("nothing painted yet, so no count", s.startsWith("عندك الشهر ده"));
        Calendar first = (Calendar) a.periodStart().clone();
        String k = a.key(first);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        a.render();
        assertEquals("one day painted, one work day", "عندك الشهر ده يوم واحد شغل و " + Loc.num(total - 1) + " Off",
                monthLine(a));
    }

    static String monthLine(MainActivity a) {
        for (String s : screen(a)) if (s.startsWith("عندك الشهر ده ")) return s;
        return null;
    }
}
