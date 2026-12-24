package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * The evening reminder is never booked for the minute it is already in (the fifth review, item 3).
 *
 * nextAt moved to tomorrow only when the time had strictly passed. The system can wake an alarm a fraction of a
 * second early, and the pass then read the time as "not yet" and booked it again, so the reminder fired twice.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NextAtMarginTest {

    @Test public void aTimeInsideTheNextMinuteIsTomorrow() {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY), minute = now.get(Calendar.MINUTE);
        long at = Reminder.nextAt(hour, minute);
        assertTrue("the same minute is tomorrow, not now: " + (at - System.currentTimeMillis()) + "ms away",
                at - System.currentTimeMillis() > 60000L);
    }

    @Test public void aTimeWellAheadIsToday() {
        Calendar now = Calendar.getInstance();
        int hour = (now.get(Calendar.HOUR_OF_DAY) + 3) % 24;
        long at = Reminder.nextAt(hour, 30);
        assertTrue("three hours ahead is still ahead", at > System.currentTimeMillis() + 60000L);
    }
}
