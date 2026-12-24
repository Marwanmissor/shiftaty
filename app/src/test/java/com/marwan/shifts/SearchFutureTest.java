package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * «دوّر في الروستر» finds a day he has written in a month still ahead (the fourth review, item 1).
 *
 * The search walked the periods backwards from this one, so a shift on next month's roster was invisible to it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SearchFutureTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        return a;
    }

    @Test public void aDayNextMonthIsFound() {
        MainActivity a = app();
        Calendar next = PeriodCalc.start(a.today(), a.startDay(), 1);
        next.add(Calendar.DAY_OF_MONTH, 2);
        String k = a.key(next);
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{1, 1, 0});
        a.saveShifts(k, l);
        RosterSearch finder = new RosterSearch(a);
        List<RosterSearch.Hit> hits = finder.find(a.hospName(1));
        assertTrue("the hospital's name finds next month's day: " + hits.size(), hits.size() > 0);
        boolean found = false;
        for (RosterSearch.Hit h : hits) if (k.equals(a.key(h.day))) found = true;
        assertTrue("and it is that day", found);
    }

    @Test public void thisMonthIsStillFirst() {
        MainActivity a = app();
        String today = a.key(a.today());
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{0, 0, 0});
        a.saveShifts(today, l);
        Calendar next = PeriodCalc.start(a.today(), a.startDay(), 1);
        List<int[]> l2 = new ArrayList<>();
        l2.add(new int[]{0, 0, 0});
        a.saveShifts(a.key(next), l2);
        List<RosterSearch.Hit> hits = new RosterSearch(a).find(a.hospName(0));
        assertEquals("the nearest day comes first", today, a.key(hits.get(0).day));
    }
}
