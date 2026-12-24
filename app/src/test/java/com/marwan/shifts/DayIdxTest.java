package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * The alarm's day number is the day the calendar is on (the fifth review, item 1).
 *
 * It was built from the instant minus the zone offset, which moved a local midnight to the day before: the pass that
 * booked an alarm and the pass that cancelled it could disagree about which day it belonged to.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DayIdxTest {

    @Test public void midnightIsItsOwnDay() {
        for (int hour : new int[]{0, 1, 12, 23}) {
            Calendar c = Calendar.getInstance();
            c.set(2026, Calendar.DECEMBER, 24, hour, 0, 0);
            c.set(Calendar.MILLISECOND, 0);
            Calendar midnight = (Calendar) c.clone();
            midnight.set(Calendar.HOUR_OF_DAY, 0);
            assertEquals("hour " + hour + " is the same day as its own midnight",
                    Reminder.dayIdx(midnight), Reminder.dayIdx(c));
        }
    }

    @Test public void theDayNumberAgreesWithTheScreen() {
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.DECEMBER, 31, 23, 30, 0);
        int want = TodayScreen.dayIndex(c) % 100000;
        assertEquals("the alarm and the screen count the same day", want < 0 ? want + 100000 : want, Reminder.dayIdx(c));
    }

    @Test public void theNextDayIsOneMore() {
        Calendar a = Calendar.getInstance(), b = (Calendar) a.clone();
        a.set(2026, Calendar.DECEMBER, 31, 23, 0, 0);
        b.set(2027, Calendar.JANUARY, 1, 0, 30, 0);
        assertEquals("across the new year the next day is one more", Reminder.dayIdx(a) + 1, Reminder.dayIdx(b));
        assertTrue("and the number stays positive", Reminder.dayIdx(b) >= 0);
    }
}
