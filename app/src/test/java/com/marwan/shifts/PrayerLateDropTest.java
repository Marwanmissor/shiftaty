package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A prayer alert that fires more than twenty minutes after its minute is dropped instead of posted: a phone that was
 * off must not tell him to pray after the prayer (the beta6 order).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PrayerLateDropTest {

    @Test public void anHourLateIsDropped() {
        long now = 1_000_000_000L;
        assertTrue("an hour late is dropped", Reminder.stalePrayer(now - 60 * 60 * 1000L, now));
        assertTrue("twenty-one minutes is dropped", Reminder.stalePrayer(now - 21 * 60 * 1000L, now));
    }

    @Test public void onTheMinuteAndAFewMinutesLateIsKept() {
        long now = 1_000_000_000L;
        assertFalse("on its minute is kept", Reminder.stalePrayer(now, now));
        assertFalse("nineteen minutes is kept", Reminder.stalePrayer(now - 19 * 60 * 1000L, now));
        assertFalse("a booking with no time on it is not judged", Reminder.stalePrayer(0L, now));
    }
}
