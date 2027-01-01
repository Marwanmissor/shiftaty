package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

/**
 * His word, 29 December: «لا يجي بس منغير كلمه متاخر». The alert that arrives late still arrives, and it reads like
 * any other prayer notification: the same title, the same body, nothing announcing that it is late. The alert is
 * posted rather than dropped, which is what the late path was fixed to do and what he is not undoing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PrayerLateTextTest {

    Context app;

    @Before public void fresh() {
        RosterDb.reset();
        app = RuntimeEnvironment.getApplication();
        Loc.attach(app);
        // the alert only exists if the app may post one: on 33 and up that is a grant, and a test that skips it would
        // be holding the refusal path instead of the wording
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
    }

    private ShadowNotificationManager nm() {
        return org.robolectric.Shadows.shadowOf((NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE));
    }

    private static String text(Notification n) { return n.extras.getString(Notification.EXTRA_TEXT, ""); }

    @Test public void aLateAlertIsPostedAndSaysNothingAboutBeingLate() {
        Reminder.notifyPrayer(app, 0, false, "05:00", true);
        Notification late = nm().getNotification(700);
        assertTrue("the late alert is posted, not dropped", late != null);
        assertFalse("and no word calls it late: " + text(late), text(late).contains("متأخرة"));
    }

    @Test public void aLateAlertReadsExactlyLikeAnOnTimeOne() {
        Reminder.notifyPrayer(app, 0, false, "05:00", true);
        String late = text(nm().getNotification(700));
        ((NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE)).cancelAll();
        Reminder.notifyPrayer(app, 0, false, "05:00", false);
        String onTime = text(nm().getNotification(700));
        assertEquals("the same title and the same body either way", onTime, late);
    }
}
