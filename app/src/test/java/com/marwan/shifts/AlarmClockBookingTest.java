package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.AlarmManager;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

/**
 * A prayer is only useful at its minute, and Doze can hold an "allow while idle" exact alarm back to the next
 * maintenance window. Every alert is booked as an alarm clock, which Doze does not defer.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmClockBookingTest {

    @Test public void anAlertIsBookedAsAnAlarmClock() {
        Context ctx = RuntimeEnvironment.getApplication();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager sm = Shadows.shadowOf(am);
        // the exact-alarm answer is a user grant on Android 12 and up, and without it the app books the inexact
        // fallback - which is the lateness itself, so this test grants it first
        sm.setCanScheduleExactAlarms(true);
        long at = System.currentTimeMillis() + 300000L;
        android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(ctx, 42,
                new android.content.Intent(ctx, Reminder.class).setAction(Reminder.ACT_PRAYER),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
        Reminder.setAt(ctx, at, pi);
        ShadowAlarmManager.ScheduledAlarm next = sm.getNextScheduledAlarm();
        assertNotNull("an alarm is booked", next);
        assertEquals("at the minute it was given", at, next.triggerAtTime);
        assertNotNull("and it is an alarm clock, which Doze does not defer", next.getAlarmClockInfo());
        assertEquals("whose icon opens the app", at, next.getAlarmClockInfo().getTriggerTime());
    }
}
