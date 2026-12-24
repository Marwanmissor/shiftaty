package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * A search result in a month still ahead opens that month (reviewer low list).
 *
 * The walk that finds the month a hit lives in only ever went backwards, so a hit in a future month opened the month
 * before it and the day the row named was not the day that opened.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SearchFutureMonthTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    @Test public void aDayTwoMonthsAheadIsTwoMonthsAhead() {
        Calendar day = PeriodCalc.start(a.today(), a.startDay(), 2);
        assertEquals("two months ahead", 2, CalendarScreen.periodOffsetOf(a, day));
        Calendar end = PeriodCalc.end(day);
        assertEquals("and its last day too", 2, CalendarScreen.periodOffsetOf(a, end));
    }

    @Test public void aDayThisMonthIsThisMonth() {
        assertEquals("the month on screen", 0, CalendarScreen.periodOffsetOf(a, a.today()));
    }

    @Test public void aDayThreeMonthsBackIsThreeBack() {
        Calendar day = PeriodCalc.start(a.today(), a.startDay(), -3);
        assertEquals("three months back", -3, CalendarScreen.periodOffsetOf(a, day));
    }
}
