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
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.tab = 1;
        a.render();
        return a;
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
