package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * A week with nothing written in it draws no week strip. The strip is one cell per day whatever the roster says, so
 * with an empty roster it drew seven em dashes under seven letters - which is what the Liquid Glass frames showed, and
 * it reads as a broken screen rather than as a quiet one (his note, 24 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WeekStripEmptyTest {

    static MainActivity open() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        return a;
    }

    @Test public void anEmptyRosterDrawsNoStrip() {
        MainActivity a = open();
        assertFalse("not one shift in the week ahead", new TodayScreen(a).weekHasWork(a.today()));
    }

    @Test public void oneShiftAnywhereInTheWeekBringsItBack() {
        MainActivity a = open();
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, 6);
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{1, 0, 0});
        a.saveShifts(a.key(d), l);
        assertTrue("the last day of the strip holds one", new TodayScreen(a).weekHasWork(a.today()));
    }
}
