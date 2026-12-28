package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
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
 * The adhkar reminder sends the morning and evening adhkar, and nothing else.
 *
 * It walked the book from the reader's own cursor, so a morning reminder could arrive with a dhikr from any chapter -
 * and the reader's place moved with it. It now sends from chapter 27 only, on its own index, and the tap opens the
 * reader on the dhikr that was sent.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AzkarNotifChapterTest {

    @Test public void theReminderSendsTheMorningAndEveningChapterOnly() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = Reminder.sp(c);
        sp.edit().clear().putString(Azkar.POS_KEY, Azkar.store(1, 0)).commit();

        List<Azkar.Chapter> chapters = AzkarReader.chaptersNow(c);
        Azkar.Chapter ch27 = null;
        for (Azkar.Chapter x : chapters) if (x.n == 27) ch27 = x;
        assertNotNull("the book has its morning and evening chapter", ch27);
        assertTrue("and it holds adhkar", ch27.items.size() > 0);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Shadows.shadowOf(nm).setNotificationsEnabled(true);
        Shadows.shadowOf((android.app.Application) c)
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        AzkarNotif.post(c, sp, AzkarTimes.MORNING);
        List<Notification> shown = Shadows.shadowOf(nm).getAllNotifications();
        assertEquals("one reminder is on the phone", 1, shown.size());
        android.content.Intent open = Shadows.shadowOf(shown.get(0).contentIntent).getSavedIntent();
        int[] pos = Azkar.position(open.getStringExtra("azkar_pos"));
        assertEquals("the tap opens the morning and evening chapter", 27, pos[0]);
    }
}
