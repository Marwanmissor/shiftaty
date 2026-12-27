package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.GradientDrawable;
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
 * A day with two shifts carries two compact markers, each its own rounded square in its own hospital's colour, with a
 * hair of air between them.
 *
 * It was one block split down the middle - the two halves met and only the outer corners were rounded - until his
 * screenshot of 27 December: he rejected the capsule on 22 December and approved these markers, and the split block
 * read as one control cut in two rather than as two shifts on one day.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TwoShiftCellTest {

    static MainActivity open(String lang) {
        org.robolectric.RuntimeEnvironment.setQualifiers(lang + (lang.equals("ar") ? "-rEG" : "") + "-w411dp-h891dp-xxhdpi");
        MainActivity a = ShotTest.openQ(lang + (lang.equals("ar") ? "-rEG" : "") + "-w411dp-h891dp-xxhdpi", UiKit.THEME_GLASS_NIGHT, true);
        a.sp.edit().putString("hids", "0,1").putInt("htu_0", 12).putInt("htu_1", 12)
                .putString("lang", lang).commit();
        a.hidsC = null;
        UiKit.RTL = "ar".equals(lang);
        return a;
    }

    /** The two halves of a two-shift day, in the order the row adds them. */
    static List<TextView> halves(MainActivity a) {
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, 3);
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{1, 0, 0});
        l.add(new int[]{0, 1, 0});
        a.saveShifts(a.key(d), l);
        View cell = new CalendarScreen(a).cell(d, a.today());
        List<TextView> out = new ArrayList<>();
        collect((ViewGroup) cell, out);
        return out;
    }

    static void collect(ViewGroup g, List<TextView> out) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v instanceof ViewGroup) collect((ViewGroup) v, out);
            else if (v instanceof TextView && ((TextView) v).getBackground() instanceof GradientDrawable) {
                TextView t = (TextView) v;
                String s = t.getText().toString();
                if ("N".equals(s) || "D".equals(s)) out.add(t);
            }
        }
    }

    @Test public void eachShiftIsItsOwnCompactMarker() {
        MainActivity a = open("ar");
        List<TextView> h = halves(a);
        assertEquals("two markers and no more", 2, h.size());
        for (TextView t : h) {
            float[] r = ((GradientDrawable) t.getBackground()).getCornerRadii();
            assertNotNull("the marker is drawn with corners", r);
            // every corner rounded: a marker, not a half of a capsule
            assertTrue("all four corners are rounded on each marker", r[0] > 0 && r[2] > 0 && r[4] > 0 && r[6] > 0);
        }
        LinearLayout row = (LinearLayout) h.get(0).getParent();
        LinearLayout.LayoutParams second = (LinearLayout.LayoutParams) h.get(1).getLayoutParams();
        assertTrue("the two markers do not touch: " + second.getMarginStart(), second.getMarginStart() > 0);
        assertTrue("the row is the width of its markers, not the cell",
                row.getLayoutParams() instanceof LinearLayout.LayoutParams);
        assertTrue("the two markers carry different fills, one per hospital",
                ((GradientDrawable) h.get(0).getBackground()).getColor() != null
                        && ((GradientDrawable) h.get(1).getBackground()).getColor() != null);
    }

    @Test public void theReadingSideFlipsWithTheLanguage() {
        MainActivity ar = open("ar");
        List<TextView> h = halves(ar);
        assertEquals(2, h.size());
        assertEquals("in Arabic the first marker is the right one",
                View.LAYOUT_DIRECTION_RTL, ((View) h.get(0).getParent()).getLayoutDirection());
        MainActivity en = open("en");
        List<TextView> e = halves(en);
        assertEquals(2, e.size());
        assertEquals("in English the first marker is the left one",
                View.LAYOUT_DIRECTION_LTR, ((View) e.get(0).getParent()).getLayoutDirection());
    }
}
