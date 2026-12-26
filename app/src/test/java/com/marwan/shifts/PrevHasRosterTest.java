package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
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
 * «انسخ روستر الشهر اللي فات» is offered exactly when there is something to copy (the fifth review, item 5).
 *
 * The line walked the two months day against day while the copy matches them by weekday, so the two disagreed about
 * whether last month had a roster. The line asks the copy now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PrevHasRosterTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        a.tab = 1;
        a.render();
        return a;
    }

    @Test public void anEmptyLastMonthHasNothingToCopy() {
        MainActivity a = app();
        assertFalse("nothing last month, so the line says so", new CalendarScreen(a).prevHasRoster());
        assertTrue("and the copy agrees", new CopyPrev(a).pairs(null).isEmpty());
    }

    @Test public void aDayLastMonthIsOfferedAndCopied() {
        MainActivity a = app();
        // the same weekday as today, so the copy has a day of this period to land on: a fixed third day of last
        // month landed on whatever weekday it landed on, and on the last day of a period there was nothing left to
        // copy into and the line was correctly empty
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar prev = PeriodCalc.start(a.today(), a.startDay(), -1);
        Calendar prevEnd = PeriodCalc.end(prev);
        while (!prev.after(prevEnd) && prev.get(Calendar.DAY_OF_WEEK) != wd) prev.add(Calendar.DAY_OF_MONTH, 1);
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{0, 0, 0});
        a.saveShifts(a.key(prev), l);
        CalendarScreen cs = new CalendarScreen(a);
        assertTrue("the line offers the copy", cs.prevHasRoster());
        assertTrue("and the copy has pairs", !new CopyPrev(a).pairs(null).isEmpty());
        assertEquals("the line and the copy answer the same", !new CopyPrev(a).pairs(null).isEmpty(), cs.prevHasRoster());
    }
}
