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

    /**
     * The reminder had one cursor shared with the reader; the plan gives it its own index inside chapter 27, so the
     * rule it holds now is that the reminder moves on and the reader's own place is not touched.
     */
    @Test public void theSameDhikrIsNotSentTwiceRunning() {
        sp().edit().clear().putBoolean(AzkarNotif.ON, false).putString(Azkar.POS_KEY, Azkar.store(1, 0)).commit();
        Context c = RuntimeEnvironment.getApplication();
        assertTrue("the book is read for the reminder", !AzkarReader.chaptersNow(c).isEmpty());
        assertTrue(AzkarNotif.post(c, sp(), AzkarTimes.MORNING));
        int first = sp().getInt(AzkarNotif.IDX, 0);
        assertTrue(AzkarNotif.post(c, sp(), AzkarTimes.EVENING));
        int second = sp().getInt(AzkarNotif.IDX, 0);
        assertNotEquals("the second reminder moved on", first, second);
        assertEquals("and the reader's own place is where he left it", Azkar.store(1, 0), sp().getString(Azkar.POS_KEY, ""));
    }

    @Test public void theReminderShowsTheBooksOwnWords() {
        sp().edit().clear().putBoolean(AzkarNotif.ON, false).commit();
        Context c = RuntimeEnvironment.getApplication();
        // the reminder sends from chapter 27 on its own index, so that is the dhikr that is due
        List<Azkar.Chapter> chapters = AzkarReader.chaptersNow(c);
        Azkar.Chapter ch27 = null;
        for (Azkar.Chapter x : chapters) if (x.n == AzkarNotif.EVENING_CHAPTER) ch27 = x;
        assertTrue("the book has its morning and evening chapter", ch27 != null && ch27.items.size() > 0);
        Azkar.Entry due = ch27.items.get(0);
        assertTrue(AzkarNotif.post(c, sp(), AzkarTimes.MORNING));
        android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        android.app.Notification n = Shadows.shadowOf(nm).getNotification(1200);
        assertTrue("the reminder is posted", n != null);
        String text = String.valueOf(n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT));
        assertTrue("the dhikr is the book's own text", text.contains(due.text));
        assertFalse("and it is not rewritten", due.text.isEmpty());
    }
}
