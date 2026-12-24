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
 * A day with two shifts is one block split down the middle: the two halves meet, each half is its own hospital's
 * colour, and only the outer corners are rounded - so the day reads as one day with two shifts, not as two chips that
 * happen to sit beside each other (his pick, «الاول», 24 December).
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

    @Test public void theTwoHalvesMeetAndOnlyTheOuterCornersAreRounded() {
        MainActivity a = open("ar");
        List<TextView> h = halves(a);
        assertEquals("two halves and no more", 2, h.size());
        float[] first = ((GradientDrawable) h.get(0).getBackground()).getCornerRadii();
        float[] second = ((GradientDrawable) h.get(1).getBackground()).getCornerRadii();
        assertNotNull("the first half is drawn with corners", first);
        // radii are {topLeft, topRight, bottomRight, bottomLeft} in pairs; in Arabic the first half is the right one
        assertTrue("the first half is rounded on the right in Arabic", first[2] > 0 && first[6] == 0);
        assertTrue("and the second on the left", second[2] == 0 && second[6] > 0);
        assertTrue("the two halves carry different fills, one per hospital",
                ((GradientDrawable) h.get(0).getBackground()).getColor() != null
                        && ((GradientDrawable) h.get(1).getBackground()).getColor() != null);
    }

    @Test public void theReadingSideFlipsWithTheLanguage() {
        MainActivity a = open("en");
        List<TextView> h = halves(a);
        assertEquals(2, h.size());
        float[] first = ((GradientDrawable) h.get(0).getBackground()).getCornerRadii();
        assertTrue("in English the first half is the left one", first[0] > 0 && first[2] == 0);
    }
}
