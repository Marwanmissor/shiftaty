package com.marwan.shifts;

import static org.junit.Assert.*;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import java.util.Arrays;
import java.util.Calendar;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

/** The alarm as the phone really behaves: in his hand, two at a time, and closed with the back key. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReleaseReviewAlarmTest {
    private static final long START = 1797504000000L;
    private Context ctx;
    private NotificationManager nm;

    @Before public void setUp() {
        // what goes up first is what these read; the card taking over from a missing screen is in AuditFixesTest
        Reminder.ringWaitMs = -1L;
        ctx = RuntimeEnvironment.getApplication();
        Shadows.shadowOf((android.app.Application) ctx).grantPermissions("android.permission.POST_NOTIFICATIONS");
        nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        posted().setNotificationsEnabled(true);
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).putString("leadList", "60").commit();
        RosterDb.get(ctx).putDay("d", today(), ShiftStore.encode(Arrays.asList(new int[]{0, 0, 0, -1}, new int[]{1, 0, 0, -1})));
    }

    @After public void drain() { Reminder.awaitLast(); Reminder.ringWaitMs = 4000L; }

    private ShadowNotificationManager posted() { return Shadows.shadowOf(nm); }
    private static String today() { return DataLayer.key(Calendar.getInstance()); }

    private void hold(boolean lit, boolean locked) {
        Shadows.shadowOf((PowerManager) ctx.getSystemService(Context.POWER_SERVICE)).setIsInteractive(lit);
        Shadows.shadowOf((android.app.KeyguardManager) ctx.getSystemService(Context.KEYGUARD_SERVICE)).setKeyguardLocked(locked);
    }

    private int fire(int kind, int pos) {
        long start = START + kind * 12 * 3600000L;
        new Reminder().onReceive(ctx, new Intent(ctx, Reminder.class).setAction(Reminder.ACT_PRE)
                .putExtra("k", today()).putExtra("kind", kind).putExtra("h", 0).putExtra("lead", 60)
                .putExtra("pos", pos).putExtra("start", start).putExtra("test", false));
        Reminder.awaitLast();
        return Reminder.preCode(start, kind, 0, pos);
    }

    @Test public void aPhoneInHisHandRingsFromTheCard() {
        hold(true, false);
        Notification n = posted().getNotification(fire(0, 0));
        assertEquals("Android shows a heads-up and no screen, so the card makes the sound", "pre_alarm", n.getChannelId());
    }

    @Test public void aDarkOrLockedPhoneRingsFromTheScreen() {
        hold(false, true);
        assertEquals("pre_alarm_v2", posted().getNotification(fire(0, 0)).getChannelId());
        hold(true, true);
        assertEquals("pre_alarm_v2", posted().getNotification(fire(0, 1)).getChannelId());
    }

    @Test public void theScreenKnowsWhichCardItRingsFor() {
        hold(false, true);
        int id = fire(0, 0);
        Intent full = Shadows.shadowOf(posted().getNotification(id).fullScreenIntent).getSavedIntent();
        assertEquals("the real alert carries its own id, not zero", id, full.getIntExtra("id", 0));
    }

    @Test public void twoAlertsKeepTheirOwnWords() {
        hold(false, true);
        int a = fire(0, 0), b = fire(1, 0);
        Intent ia = Shadows.shadowOf(posted().getNotification(a).fullScreenIntent).getSavedIntent();
        Intent ib = Shadows.shadowOf(posted().getNotification(b).fullScreenIntent).getSavedIntent();
        assertEquals(a, ia.getIntExtra("id", 0));
        assertEquals(b, ib.getIntExtra("id", 0));
    }

    private boolean stuck(int id) { return (posted().getNotification(id).flags & Notification.FLAG_ONGOING_EVENT) != 0; }

    @Test public void aSecondAlertTakesTheScreenAndLetsTheFirstCardGo() {
        hold(false, true);
        int a = fire(0, 0), b = fire(1, 0);
        ActivityController<AlarmActivity> c =
                Robolectric.buildActivity(AlarmActivity.class, AlarmActivity.ring(ctx, a, "الأول", "نص")).setup();
        c.newIntent(AlarmActivity.ring(ctx, b, "التاني", "نص"));
        assertFalse("the first card can be swiped", stuck(a));
        assertTrue("the second still waits for an answer", stuck(b));
        android.view.ViewGroup box = (android.view.ViewGroup)
                ((android.view.ViewGroup) c.get().findViewById(android.R.id.content)).getChildAt(0);
        assertEquals("التاني", ((android.widget.TextView) box.getChildAt(0)).getText().toString());
    }

    @Test public void backLetsTheCardGoToo() {
        hold(false, true);
        int a = fire(0, 0);
        ActivityController<AlarmActivity> c =
                Robolectric.buildActivity(AlarmActivity.class, AlarmActivity.ring(ctx, a, "الأول", "نص")).setup();
        c.get().finish();
        c.pause().stop().destroy();
        assertFalse(stuck(a));
    }
}
