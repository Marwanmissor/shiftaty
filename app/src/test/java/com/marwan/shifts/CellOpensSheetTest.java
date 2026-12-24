package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;

/**
 * A day in the calendar that holds a shift opens the day sheet when he taps it (his list of 24 December, item 1).
 *
 * The short entry belongs to the empty day, where there is nothing to edit yet; a day that already carries a shift
 * opens the full sheet, so nothing he wrote is hidden behind the fast path. DialogLayer.openDayKey is the sheet's own
 * record of the day it is open for, which is what this reads.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CellOpensSheetTest {

    private static MainActivity calendar() {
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

    @Test public void aDayWithAShiftOpensTheDaySheet() {
        MainActivity a = calendar();
        // a day this fixture gives a shift to
        String k = null;
        for (int dom = 1; dom <= 28; dom++) {
            String key = a.key(day(a, dom));
            if (!a.shiftsOn(key).isEmpty()) { k = key; break; }
        }
        assertNotNull("the month has a day with a shift in it", k);
        assertTrue("and the grid drew its cell", a.cellViews.containsKey(k));
        a.cellViews.get(k).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the tap opens the day sheet for that day", k, a.openDayKey);
    }

    @Test public void anEmptyDayTakesTheShortPath() {
        MainActivity a = calendar();
        // the fixture fills every day, so one is emptied here: an off day still holds an entry, an empty day does not
        String k = a.key(day(a, 12));
        a.saveShifts(k, new ArrayList<int[]>());
        a.render();
        assertTrue("day 12 is empty", a.shiftsOn(k).isEmpty());
        a.cellViews.get(k).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNull("an empty day does not open the full sheet", a.openDayKey);
    }
}
