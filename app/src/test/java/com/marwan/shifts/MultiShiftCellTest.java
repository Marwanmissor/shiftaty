package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * A day with more than one shift in the month cell (his voice note, 24 December).
 *
 * The cell has room for the number and one line under it. Two codes on that line used to overlap each other and
 * their marks, and stacking them one per line pushed the last one past the cell's bottom edge. Now the line holds
 * up to two codes, each in its own hospital's colour with its own letter, and a third or fourth is a count beside
 * them - and nothing in the cell may reach past its height.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
public class MultiShiftCellTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-night-xxhdpi", UiKit.THEME_SANDSTONE_NIGHT, true);
        ShotTest.seed(a);
        a.sp.edit().putString("hids", "0,1,2,3").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_SANDSTONE_NIGHT);
        UiKit.RTL = true;
        return a;
    }

    private static void day(MainActivity a, int dom, int... hospKinds) {
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, dom - 1);
        String k = a.key(d);
        List<int[]> l = a.shiftsOnL("d_", k);
        for (int i = 0; i < hospKinds.length; i++) a.putShift(k, l, hospKinds[i], i);
        a.saveShifts(k, l);
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    /** the cell for that day, measured and laid out at the size the month grid gives it */
    private static View cell(MainActivity a, int dom, float fontScale) {
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, dom - 1);
        View c = new CalendarScreen(a).cell(d, (Calendar) a.periodStart().clone());
        float dn = a.getResources().getDisplayMetrics().density;
        int w = Math.round(150 * dn * fontScale);
        int h = Math.round(56 * dn * fontScale);
        c.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        c.layout(0, 0, w, h);
        return c;
    }

    /** every text in the cell gets at least the height its own font needs: a squeezed line is a clipped line */
    @Test public void noTextInTheCellIsSqueezedBelowItsOwnLineHeight() {
        for (float fs : new float[]{1f, 1.3f}) {
            MainActivity a = app();
            day(a, 7, 1, 0);
            day(a, 8, 1, 0, 1);
            day(a, 9, 1, 0, 1, 0);
            for (int dom : new int[]{7, 8, 9}) {
                View c = cell(a, dom, fs);
                List<TextView> tv = new ArrayList<>();
                collect(c, tv);
                assertTrue("the cell for day " + dom + " has text in it", tv.size() >= 2);
                for (TextView t : tv) {
                    android.text.TextPaint pt = t.getPaint();
                    int need = Math.round(pt.getFontMetrics().bottom - pt.getFontMetrics().top)
                            + t.getPaddingTop() + t.getPaddingBottom();
                    assertTrue("at fontScale " + fs + ", day " + dom + ": «" + t.getText() + "» needs " + need
                            + " but has " + t.getMeasuredHeight(), t.getMeasuredHeight() + 1 >= need);
                }
            }
        }
    }

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView && ((TextView) v).getText().length() > 0) out.add((TextView) v);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void threeAndFourShiftsShowACountAndTwoDoNot() {
        MainActivity a = app();
        day(a, 7, 1, 0);
        day(a, 8, 1, 0, 1);
        day(a, 9, 1, 0, 1, 0);
        List<String> two = new ArrayList<>();
        texts(cell(a, 7, 1f), two);
        List<String> three = new ArrayList<>();
        texts(cell(a, 8, 1f), three);
        List<String> four = new ArrayList<>();
        texts(cell(a, 9, 1f), four);
        assertEquals("two shifts, no count: " + two, 0, countOf(two, "+"));
        assertEquals("three shifts, one more: " + three, 1, countOf(three, "+"));
        assertEquals("four shifts, two more: " + four, 1, countOf(four, "+"));
        assertTrue("three shifts count the one left over: " + three, three.contains("+" + MainActivity.ar(1)));
        assertTrue("four shifts count the two left over: " + four, four.contains("+" + MainActivity.ar(2)));
    }

    private static int countOf(List<String> l, String prefix) {
        int n = 0;
        for (String s : l) if (s.startsWith(prefix)) n++;
        return n;
    }
}
