package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The strip's next prayer wraps past Isha into tomorrow's Fajr. After the last prayer of the day it used to light
 * nothing at all, which reads as a broken row at one in the morning (the Dhuhr-at-01:02 finding, scoped by him to the
 * wrap and not the calculation - the strip is right all day).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PrayerNextWrapTest {

    static final String[] T = {"05:16", "06:44", "12:18", "15:30", "19:02"};

    @Test public void duringTheDayTheNextOneIsLit() {
        assertEquals("just after Fajr, Dhuhr is next", 2, Prayer.nextOrWrap(T, 7 * 60));
        assertEquals("at midday, Asr is next", 3, Prayer.nextOrWrap(T, 12 * 60 + 30));
    }

    @Test public void afterIshaItWrapsToTomorrowsFajr() {
        assertEquals("one in the morning lights Fajr", 0, Prayer.nextOrWrap(T, 60));
        assertEquals("just after Isha lights Fajr too", 0, Prayer.nextOrWrap(T, 19 * 60 + 30));
    }

    @Test public void noTimesAtAllLightsNothing() {
        assertEquals("nothing to light", -1, Prayer.nextOrWrap(null, 600));
        assertEquals("an empty day lights nothing", -1, Prayer.nextOrWrap(new String[0], 600));
    }
}
