package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * The adhkar reminders: their own switch, their own channel, fixed times inside the day, and one cursor shared with
 * the reader so the same dhikr is not sent twice running. His decision of 27 December.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AzkarNotifTest {

    @org.junit.Before public void allowNotifications() {
        // a reminder the phone will not show is not a sent reminder: the test grants the permission the app asks for
        Shadows.shadowOf((android.app.Application) RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
    }

    private SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    private int booked() {
        AlarmManager am = (AlarmManager) RuntimeEnvironment.getApplication().getSystemService(Context.ALARM_SERVICE);
        return Shadows.shadowOf(am).getScheduledAlarms().size();
    }

    @Test public void offBooksNothing() {
        sp().edit().clear().putBoolean(AzkarNotif.ON, false).commit();
        AzkarNotif.schedule(RuntimeEnvironment.getApplication(), sp());
        assertEquals("switched off, nothing is booked", 0, booked());
    }

    @Test public void onBooksBothSlotsForThreeDays() {
        sp().edit().clear().putBoolean(AzkarNotif.ON, true).commit();
        AzkarNotif.schedule(RuntimeEnvironment.getApplication(), sp());
        // three days of two slots, less the ones already gone today
        int n = booked();
        assertTrue("both slots are booked for the days ahead (" + n + ")", n >= 3 && n <= 6);
    }

    @Test public void theSameDhikrIsNotSentTwiceRunning() {
        sp().edit().clear().putBoolean(AzkarNotif.ON, false).commit();
        Context c = RuntimeEnvironment.getApplication();
        assertTrue("the book is read for the reminder", !AzkarReader.chaptersNow(c).isEmpty());
        assertTrue(AzkarNotif.post(c, sp(), AzkarTimes.MORNING));
        String first = sp().getString(Azkar.POS_KEY, "");
        assertTrue(AzkarNotif.post(c, sp(), AzkarTimes.EVENING));
        String second = sp().getString(Azkar.POS_KEY, "");
        assertNotEquals("the second reminder moved on", first, second);
        assertTrue("and the place it wrote is a real one", Azkar.position(second)[0] >= 1);
    }

    @Test public void theReminderShowsTheBooksOwnWords() {
        sp().edit().clear().putBoolean(AzkarNotif.ON, false).commit();
        Context c = RuntimeEnvironment.getApplication();
        List<Azkar.Chapter> chapters = AzkarReader.chaptersNow(c);
        int[] pos = Azkar.position(sp().getString(Azkar.POS_KEY, ""));
        Azkar.Entry due = chapters.get(pos[0] - 1).items.get(AzkarTimes.next(pos[1], chapters.get(pos[0] - 1).items.size()));
        assertTrue(AzkarNotif.post(c, sp(), AzkarTimes.MORNING));
        android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        android.app.Notification n = Shadows.shadowOf(nm).getNotification(1200);
        assertTrue("the reminder is posted", n != null);
        String text = String.valueOf(n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT));
        assertTrue("the dhikr is the book's own text", text.contains(due.text));
        assertFalse("and it is not rewritten", due.text.isEmpty());
    }
}
