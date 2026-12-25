package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

/**
 * A time that has already gone is never booked, and a prayer alert with no time on its intent is judged by the time it
 * was meant for. Together these are what stop a missed prayer surfacing fifty minutes late: AlarmManager fires a past
 * AlarmClockInfo at once, and the staleness guard could not judge a booking that carried no time.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmPastBookingTest {

    Context app;

    @Before public void fresh() {
        RosterDb.reset();
        app = RuntimeEnvironment.getApplication();
    }

    static int booked(Context app) {
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager s = Shadows.shadowOf(am);
        return s.getScheduledAlarms().size();
    }

    @Test public void aTimeAlreadyGoneIsNeverBooked() {
        long past = System.currentTimeMillis() - 50 * 60 * 1000L;   // Asr at 14:40 surfacing at 15:30
        Reminder.setAt(app, past, Reminder.pi(app, 7777, new Intent(app, MainActivity.class),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT));
        assertEquals("a past time books nothing", 0, booked(app));
    }

    @Test public void aTimeStillAheadIsBooked() {
        long soon = System.currentTimeMillis() + 10 * 60 * 1000L;
        Reminder.setAt(app, soon, Reminder.pi(app, 7778, new Intent(app, MainActivity.class),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT));
        assertEquals("a time ahead is booked", 1, booked(app));
    }

    @Test public void anAlertWithNoTimeOnItIsJudgedByTheTimeItWasFor() {
        // yesterday's cache, so the time it was meant for is a day old
        Calendar y = Reminder.cairoDay(-1);
        String key = PrayerCache.key(y);
        java.util.LinkedHashMap<String, String[]> one = new java.util.LinkedHashMap<>();
        one.put(key, new String[]{"05:00", "06:30", "12:45", "15:40", "19:10"});
        PrayerCache.save(app.getSharedPreferences("shifts", Context.MODE_PRIVATE), key.substring(0, 7), one);
        long meant = Reminder.expectedPrayer(app.getSharedPreferences("shifts", Context.MODE_PRIVATE), key, 3, false);
        assertTrue("the time it was meant for is worked out from the cache", meant > 0);
        assertTrue("and it is judged late, so the receiver drops it",
                Reminder.stalePrayer(meant, System.currentTimeMillis()));
    }
}
