package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

import java.util.Calendar;

/**
 * The card after the sound has stopped: it stays, so the question can still be answered from it, and it can be swiped
 * away, so it does not nag. His ruling of 1 January: the screen's own «وقف» stops the sound and lets the card go; the
 * notification's own «وقف» keeps taking it down outright.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmCardSwipeTest {

    /**
     * Nothing the receiver started may outlive the test that started it: the work is on its own thread, and a write
     * that lands after this class's own wipe is a row the next class reads and did not put there.
     */
    @org.junit.After public void drainTheReceiver() { Reminder.awaitLast(); }


    private static Context ctx() {
        Context c = RuntimeEnvironment.getApplication();
        Shadows.shadowOf((android.app.Application) c).grantPermissions("android.permission.POST_NOTIFICATIONS");
        Shadows.shadowOf((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).setNotificationsEnabled(true);
        return c;
    }

    private static ShadowNotificationManager posted() {
        return Shadows.shadowOf((NotificationManager) ctx().getSystemService(Context.NOTIFICATION_SERVICE));
    }

    private static String today() { return DataLayer.key(Calendar.getInstance()); }

    @Test public void theScreensOwnStopLetsTheCardBeSwiped() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("leadList", "60").commit();
        RosterDb.get(ctx).putDay("d", today(), ShiftStore.encode(java.util.Arrays.asList(new int[]{0, 0, 0, -1})));
        long start = 1797504000000L;
        new Reminder().onReceive(ctx, new Intent(ctx, Reminder.class).setAction(Reminder.ACT_PRE)
                .putExtra("k", today()).putExtra("kind", 0).putExtra("h", 0).putExtra("lead", 60)
                .putExtra("pos", 0).putExtra("start", start).putExtra("test", false));
        Reminder.awaitLast();
        int id = Reminder.preCode(start, 0, 0, 0);
        assertNotNull("the alarm is posted", posted().getNotification(id));

        Intent in = AlarmActivity.ring(ctx, id, "المنبه", "شيفتك بعد ساعة");
        ActivityController<AlarmActivity> c = Robolectric.buildActivity(AlarmActivity.class, in).setup();
        android.view.ViewGroup root = c.get().findViewById(android.R.id.content);
        android.view.ViewGroup box = (android.view.ViewGroup) root.getChildAt(0);
        box.getChildAt(2).performClick();   // the one control on the ring: «وقف»

        Notification n = posted().getNotification(id);
        assertNotNull("the card stays so the question can still be answered from it", n);
        assertEquals("and it can be swiped away now", 0, n.flags & Notification.FLAG_ONGOING_EVENT);
        assertEquals("with nothing asking for the screen", null, n.fullScreenIntent);
    }
}
