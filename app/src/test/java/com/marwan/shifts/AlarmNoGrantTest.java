package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

/**
 * Without the exact-alarm grant, booking must not throw: setAlarmClock is an exact-alarm call, and a receiver that
 * throws posts nothing at all, which is worse than an alert that arrives late. The app falls back to the inexact
 * booking it used before.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmNoGrantTest {

    @Test public void anUngrantedPhoneStillGetsItsAlertBooked() {
        Context ctx = RuntimeEnvironment.getApplication();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager sm = Shadows.shadowOf(am);
        sm.setCanScheduleExactAlarms(false);
        long at = System.currentTimeMillis() + 300000L;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 43,
                new Intent(ctx, Reminder.class).setAction(Reminder.ACT_PRAYER),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Reminder.setAt(ctx, at, pi);
        ShadowAlarmManager.ScheduledAlarm next = sm.getNextScheduledAlarm();
        assertNotNull("the alert is still booked", next);
        assertNull("as the inexact booking, not an alarm clock", next.getAlarmClockInfo());
    }
}
