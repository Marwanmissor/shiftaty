package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The roster bar and the cap (his voice note, 24 December).
 *
 * The bar sits under the date on Today and under the month on the calendar, always, and says which roster is in
 * front of him before he taps anything. The list ends with «إضافة روستر كمان», and at three rosters that row is
 * replaced by the sentence that says three is the end, so the fourth tap cannot exist.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterBarTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1,2,3").commit();
        a.hidsC = null;
        ShotTest.seed(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        return a;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    private static boolean has(List<String> l, String s) {
        for (String x : l) if (x.equals(s)) return true;
        return false;
    }

    private static boolean startsWithAny(List<String> l, String s) {
        for (String x : l) if (x.startsWith(s)) return true;
        return false;
    }

    @Test public void theBarIsOnTodayAndOnTheCalendar() {
        MainActivity a = app();
        for (int tab : new int[]{0, 1}) {
            a.tab = tab;
            a.render();
            List<String> l = new ArrayList<>();
            texts(a.getWindow().getDecorView(), l);
            // one name, and the word «الروستر» is not in front of it: the bar said the same word twice, and beside
            // the calendar's own header it said it three times (his screenshot, 24 December)
            assertFalse("tab " + tab + " does not carry the word on its own: " + l,
                    has(l, Loc.en ? "Roster" : "الروستر"));
            assertTrue("tab " + tab + " carries the roster's name: " + l,
                    startsWithAny(l, a.rosterName(a.activeRoster())));
        }
    }

    @Test public void theBarShowsTheRosterHeSwitchedTo() {
        MainActivity a = app();
        android.content.SharedPreferences.Editor e0 = a.sp.edit();
        DataLayer.setRosters(e0, 0, Arrays.asList(1, 2));
        e0.commit();
        a.hidsC = null;
        a.switchRoster(2);
        a.sp.edit().putString("rn2", "المستشفى التاني").commit();
        a.tab = 0;
        a.render();
        List<String> l = new ArrayList<>();
        texts(a.getWindow().getDecorView(), l);
        assertTrue("the bar names the roster he is in: " + l, startsWithAny(l, "المستشفى التاني"));
        assertTrue("and not the first one: " + l, !startsWithAny(l, a.rosterName(1)));
    }

    @Test public void threeRostersIsTheEnd() {
        MainActivity a = app();
        android.content.SharedPreferences.Editor e1 = a.sp.edit();
        DataLayer.setRosters(e1, 0, Arrays.asList(1, 2));
        DataLayer.setRosters(e1, 1, Arrays.asList(1, 3));
        e1.commit();
        a.hidsC = null;
        assertEquals("three rosters are on the phone", 3, a.rosters().size());
        assertEquals("the cap is three", 3, DataLayer.MAX_ROSTERS);
        a.newRoster();
        assertEquals("a fourth roster is refused", 3, a.rosters().size());
        assertEquals("and nothing was numbered past three", 3, a.maxRosterUsed());
    }
}
