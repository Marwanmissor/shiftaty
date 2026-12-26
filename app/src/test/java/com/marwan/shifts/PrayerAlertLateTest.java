package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The Isha alert that arrived eighteen minutes late: the phone held the alarm, and the twenty-minute guard would have
 * thrown the next one away. A late alert is posted now, with the prayer's own time on it, and the settings row says
 * which of the two things that make an alert late is in the way.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PrayerAlertLateTest {

    static Context ctx() {
        Context c = RuntimeEnvironment.getApplication();
        // the app asks for notifications on the first run; a test has to grant what the phone would
        Shadows.shadowOf((android.app.Application) c).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        Loc.attach(c);   // the receiver does this too: without it every string is a bare resource id
        return c;
    }

    @Test public void aLateAlertIsPostedWithItsOwnTime() {
        Context c = ctx();
        c.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().putString(PrayerCache.K_CACHE,
                "{\"2026-12\":{\"2026-12-26\":[\"05:00\",\"12:30\",\"15:00\",\"17:00\",\"18:25\"]}}").commit();
        Intent in = new Intent(c, Reminder.class).setAction(Reminder.ACT_PRAYER)
                .putExtra("idx", 4).putExtra("day", "2026-12-26")
                .putExtra("at", System.currentTimeMillis() - 18 * 60 * 1000L);   // eighteen minutes late
        Reminder.pray(c, c.getSharedPreferences("shifts", Context.MODE_PRIVATE), in);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification n = Shadows.shadowOf(nm).getNotification(704);
        assertNotNull("the late alert was posted, not dropped", n);
        String text = n.extras.getString(Notification.EXTRA_TEXT, "");
        assertTrue("it carries the prayer's own time: " + text, text.contains("٦:٢٥") || text.contains("6:25"));
    }

    @Test public void anAlertThreeHoursLateIsNotPostedAsNews() {
        Context c = ctx();
        c.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().putString(PrayerCache.K_CACHE,
                "{\"2026-12\":{\"2026-12-26\":[\"05:00\",\"12:30\",\"15:00\",\"17:00\",\"18:25\"]}}").commit();
        Intent in = new Intent(c, Reminder.class).setAction(Reminder.ACT_PRAYER)
                .putExtra("idx", 4).putExtra("day", "2026-12-26")
                .putExtra("at", System.currentTimeMillis() - 4 * 60 * 60 * 1000L);
        Reminder.pray(c, c.getSharedPreferences("shifts", Context.MODE_PRIVATE), in);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        assertEquals("four hours on, the day has moved", null, Shadows.shadowOf(nm).getNotification(704));
    }

    @Test public void theTestAlertIsBookedThroughTheAlarmPath() {
        Context c = ctx();
        Reminder.testAlertIn(c, 60);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        assertTrue("the test alert is a real alarm, not a notification posted by hand",
                Shadows.shadowOf(am).getNextScheduledAlarm() != null);
    }
}
