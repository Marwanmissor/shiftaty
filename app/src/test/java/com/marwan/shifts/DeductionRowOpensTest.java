package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * A deduction he can read is a day he can open. The lines under the attendance card were plain labels: the reason was
 * on screen and tapping it did nothing. Each line now carries the day it came from, taken in the same walk that
 * produced it, so it opens that day and never another deduction's day.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DeductionRowOpensTest {

    static MainActivity twoDeductions() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        Calendar d1 = (Calendar) a.periodStart().clone();
        d1.add(Calendar.DAY_OF_MONTH, 1);
        Calendar d2 = (Calendar) a.periodStart().clone();
        d2.add(Calendar.DAY_OF_MONTH, 2);
        a.saveShifts(a.key(d1), new ArrayList<>(Arrays.asList(new int[]{0, 0, ShiftStore.ST_DEDUCT, -1})));
        a.saveShifts(a.key(d2), new ArrayList<>(Arrays.asList(new int[]{0, 0, ShiftStore.ST_DEDUCT, -1})));
        return a;
    }

    @Test public void eachDeductionCarriesItsOwnDay() {
        MainActivity a = twoDeductions();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("two deductions, two lines", 2, g.ded.size());
        assertEquals("and a day beside each line", g.ded.size(), g.dedKeys.size());
        assertFalse("the days are the days they came from",
                g.dedKeys.get(0).equals(g.dedKeys.get(1)));
        Calendar d1 = (Calendar) a.periodStart().clone();
        d1.add(Calendar.DAY_OF_MONTH, 1);
        Calendar d2 = (Calendar) a.periodStart().clone();
        d2.add(Calendar.DAY_OF_MONTH, 2);
        assertTrue("the first is the first day", g.dedKeys.contains(a.key(d1)));
        assertTrue("the second is the second day", g.dedKeys.contains(a.key(d2)));
    }

    @Test public void theLineTakesATap() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar d1 = (Calendar) a.periodStart().clone();
        d1.add(Calendar.DAY_OF_MONTH, 1);
        a.saveShifts(a.key(d1), new ArrayList<>(Arrays.asList(new int[]{0, 0, ShiftStore.ST_DEDUCT, -1})));
        InsightsScreen s = new InsightsScreen(a);
        android.widget.LinearLayout root = new android.widget.LinearLayout(a);
        s.build(root);
        int tappable = 0;
        for (TextView t : texts(root)) {
            if (t.getText() != null && t.getText().toString().startsWith("✕ ") && t.hasOnClickListeners()) tappable++;
        }
        assertTrue("every deduction line takes a tap: " + tappable, tappable >= 1);
    }

    static java.util.List<TextView> texts(android.view.View v) {
        java.util.List<TextView> out = new ArrayList<>();
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(texts(g.getChildAt(i)));
        }
        return out;
    }
}
