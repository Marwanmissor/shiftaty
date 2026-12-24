package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * A day opened from outside lands on the month that holds it (the third review, item 8).
 *
 * The walk to the right month compared the day, taken at noon, against the last day's midnight: noon is not before
 * midnight, so the last day of the month opened the month after it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class OpenDayFromIntentTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        return a;
    }

    private static void open(MainActivity a, String key) {
        Intent i = new Intent();
        i.putExtra("day", key);
        a.openDayFromIntent(i);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    }

    @Test public void theLastDayOfTheMonthOpensItsOwnMonth() {
        MainActivity a = app();
        String last = a.key(PeriodCalc.end(a.periodStart()));
        open(a, last);
        assertEquals("the last day opens the month it is in", 0, a.periodOffset);
        assertEquals("and its own sheet", last, a.openDayKey);
    }

    @Test public void theFirstDayOfTheMonthOpensItsOwnMonth() {
        MainActivity a = app();
        String first = a.key(a.periodStart());
        open(a, first);
        assertEquals("the first day opens its own month", 0, a.periodOffset);
        assertEquals("and its own sheet", first, a.openDayKey);
    }

    @Test public void aDayOfTheNextMonthOpensTheNextMonth() {
        MainActivity a = app();
        Calendar next = PeriodCalc.start(a.today(), a.startDay(), 1);
        String key = a.key(next);
        open(a, key);
        assertEquals("a day of the next month opens it", 1, a.periodOffset);
        assertNotNull("and its sheet opened", a.openDayKey);
    }
}
