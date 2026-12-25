package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * A clash is a quiet dot on the cell and a line before the month starts (his list of 24 December, item 2).
 *
 * The cell used to put a warning sign inside the date, which made a clashing day's number look unlike every other
 * number in the month. The day is a day now, the mark is a small dot in the cell's corner, and the month says how
 * many days clash while he is still planning it instead of on the morning of.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ClashMarkTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        // a clash of its own, on a day of this month: the shared seed's rhythm never puts a night immediately before
        // a day (it goes day, night, off), so the month it produced carried no clashing day at all and the dot was
        // never exercised. A night at one hospital ending as a day at another begins is the clash the app warns about.
        clashPair(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.tab = 1;
        a.render();
        return a;
    }

    /** A night at hospital 0 on one day and a day at hospital 1 on the next: they meet at 08:00 with no travel gap. */
    private static void clashPair(MainActivity a) {
        Calendar night = (Calendar) a.periodStart().clone();
        night.add(Calendar.DAY_OF_MONTH, 9);
        Calendar morning = (Calendar) night.clone();
        morning.add(Calendar.DAY_OF_MONTH, 1);
        String kn = a.key(night), km = a.key(morning);
        a.saveShifts(kn, new ArrayList<>(java.util.Arrays.asList(new int[]{1, 0, 0, 0})));
        a.saveShifts(km, new ArrayList<>(java.util.Arrays.asList(new int[]{0, 1, 0, 0})));
        a.render();
    }

    private static Calendar day(MainActivity a, int dom) {
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, dom - 1);
        return d;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    /** the day number is a number: no sign inside it, whichever way the month clashes */
    @Test public void theDayNumberCarriesNoSign() {
        MainActivity a = app();
        int checked = 0;
        for (int dom = 1; dom <= 28; dom++) {
            String k = a.key(day(a, dom));
            View cell = a.cellViews.get(k);
            assertNotNull("the grid drew day " + dom, cell);
            List<String> t = new ArrayList<>();
            texts(cell, t);
            for (String s : t) {
                assertTrue("day " + dom + " carries a sign inside its text: «" + s + "»", s.indexOf('\u26A0') < 0);
            }
            checked++;
        }
        assertEquals(28, checked);
    }

    /** a day that clashes carries the dot, and a day that does not carries nothing extra */
    @Test public void theClashingDayCarriesTheDot() {
        MainActivity a = app();
        int clashDays = 0, dotDays = 0;
        for (int dom = 1; dom <= 28; dom++) {
            String k = a.key(day(a, dom));
            boolean clash = !a.clashesOn(k).isEmpty();
            View cell = a.cellViews.get(k);
            boolean wrapped = cell.getParent() instanceof android.widget.FrameLayout
                    && ((ViewGroup) cell.getParent()).getChildCount() == 2;
            if (clash) { clashDays++; if (wrapped) dotDays++; }
            else assertTrue("a day with no clash has no dot: " + dom, !wrapped);
        }
        assertTrue("the month has clashing days to mark: " + clashDays, clashDays > 0);
        assertEquals("every clashing day carries the dot: " + dotDays + " of " + clashDays, clashDays, dotDays);
    }


    /** the dot sits inside the cell, not on its edge, and it stays there when the day is the selected one */
    @Test public void theDotIsInsideTheCellAndStaysWhenSelected() {
        MainActivity a = app();
        String first = null;
        for (Calendar c = (Calendar) a.periodStart().clone(); !c.after(a.periodEnd()); c.add(Calendar.DAY_OF_MONTH, 1))
            if (!a.clashesOn(a.key(c)).isEmpty()) { first = a.key(c); break; }
        assertNotNull("the month has a clashing day", first);
        a.selected.clear();
        a.selected.add(first);
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        View cell = a.cellViews.get(first);
        ViewGroup wrap = (ViewGroup) cell.getParent();
        assertEquals("the wrapper holds the cell and the dot", 2, wrap.getChildCount());
        View dot = wrap.getChildAt(1);
        assertEquals("the dot is the last thing drawn in the cell", dot, wrap.getChildAt(wrap.getChildCount() - 1));
        assertTrue("the dot has a size: " + dot.getWidth() + "x" + dot.getHeight(), dot.getWidth() > 0 && dot.getHeight() > 0);
        assertTrue("the dot is inside the cell: left " + dot.getLeft(), dot.getLeft() >= 8);
        assertTrue("the dot is inside the cell: top " + dot.getTop(), dot.getTop() >= 8);
        assertTrue("the dot is inside the cell: right " + dot.getRight() + " of " + wrap.getWidth(),
                dot.getRight() <= wrap.getWidth() - 8);
        assertTrue("the dot is inside the cell: bottom " + dot.getBottom() + " of " + wrap.getHeight(),
                dot.getBottom() <= wrap.getHeight() - 8);
        assertEquals("and it is visible", View.VISIBLE, dot.getVisibility());
    }


    /**
     * The line and the dots come from the same reading of the month: the same count, the same days, and the first day
     * the line names is the first day that carries a dot (his note, 24 December).
     */
    @Test public void theLineAndTheDotsAgreeDayForDay() {
        MainActivity a = app();
        List<String> dotted = new ArrayList<>();
        String firstDotted = null;
        for (Calendar c = (Calendar) a.periodStart().clone(); !c.after(a.periodEnd()); c.add(Calendar.DAY_OF_MONTH, 1)) {
            String k = a.key(c);
            View cell = a.cellViews.get(k);
            boolean dot = cell != null && cell.getParent() instanceof android.widget.FrameLayout
                    && ((ViewGroup) cell.getParent()).getChildCount() == 2;
            boolean clash = !a.clashesOn(k).isEmpty();
            assertEquals("day " + k + ": a dot if and only if it clashes", clash, dot);
            if (dot) {
                dotted.add(MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)));
                if (firstDotted == null) firstDotted = MainActivity.ar(c.get(Calendar.DAY_OF_MONTH));
            }
        }
        // the line the screen drew, read back off the screen
        List<String> t = new ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        String line = null;
        for (String s : t) if (s.indexOf('\u26A0') == 0 && s.indexOf('\u00B7') > 0) line = s;
        assertNotNull("the month drew its clash line: " + t, line);
        assertTrue("the line counts the dotted days (" + dotted.size() + "): " + line,
                line.contains(MainActivity.ar(dotted.size())));
        assertTrue("the line names the first dotted day (" + firstDotted + "): " + line,
                firstDotted == null || line.contains(firstDotted));
    }

    /** the month says how many of its days clash, before it starts */
    @Test public void theMonthSaysHowManyDaysClash() {
        MainActivity a = app();
        // the whole month, not the first twenty-eight days: the fixture's last days clash too
        int clashDays = 0;
        for (Calendar c = (Calendar) a.periodStart().clone(); !c.after(a.periodEnd()); c.add(Calendar.DAY_OF_MONTH, 1))
            if (!a.clashesOn(a.key(c)).isEmpty()) clashDays++;
        List<String> t = new ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        boolean found = false;
        for (String s : t) if (s.contains(MainActivity.ar(clashDays)) && s.contains("\u00B7")) found = true;
        assertTrue("the month carries its clash line for " + clashDays + " days: " + t, found);
    }
}
