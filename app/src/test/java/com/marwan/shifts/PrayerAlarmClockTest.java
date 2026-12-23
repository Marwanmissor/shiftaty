package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * The prayer alarm is set at the clock minute the table gives (reviewer item 8).
 *
 * The code set HOUR_OF_DAY to 0 and then MINUTE to the elapsed count, so the day rolled forward in whole hours and on
 * the two days a year Egypt moves its clocks the alarm rang an hour out. Hour and minute are now set as the clock
 * reads them.
 */
public class PrayerAlarmClockTest {

    private static Calendar day(int y, int m, int d, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz);
        c.clear();
        c.set(y, m - 1, d);
        return c;
    }

    @Test public void theAlarmLandsOnTheClockMinute() {
        TimeZone cairo = TimeZone.getTimeZone("Africa/Cairo");
        Calendar at = Reminder.prayerAt(day(2026, 4, 25, cairo), 19 * 60 + 5);
        assertEquals("19:05 on the wall", 19, at.get(Calendar.HOUR_OF_DAY));
        assertEquals(5, at.get(Calendar.MINUTE));
    }

    @Test public void theSpringForwardDayIsStillOnTheClock() {
        // Egypt moves its clocks forward on the last Friday of April: 24 April 2026
        TimeZone cairo = TimeZone.getTimeZone("Africa/Cairo");
        Calendar at = Reminder.prayerAt(day(2026, 4, 24, cairo), 19 * 60 + 5);
        assertEquals("the day the clocks move does not shift the alarm", 19, at.get(Calendar.HOUR_OF_DAY));
        assertEquals(5, at.get(Calendar.MINUTE));
    }

    @Test public void theAutumnDayIsStillOnTheClock() {
        TimeZone cairo = TimeZone.getTimeZone("Africa/Cairo");
        Calendar at = Reminder.prayerAt(day(2026, 10, 29, cairo), 5 * 60 + 30);
        assertEquals(5, at.get(Calendar.HOUR_OF_DAY));
        assertEquals(30, at.get(Calendar.MINUTE));
    }
}
