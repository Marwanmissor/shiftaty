package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.os.Build;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

import java.util.Calendar;

/**
 * The shift alert rings like an alarm: his decision of 1 January, in his own words a real ringing alarm like the
 * competitor's, over the lock screen, on silent, with the screen off.
 *
 * The alert was one high-importance notification: no alarm channel, no category, no full-screen intent, so it made a
 * sound once and stayed in the shade, and a phone on silent said nothing at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmRingTest {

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

    private static void settings(Context ctx, String leads) {
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("leadList", leads).commit();
    }

    private static String today = DataLayer.key(Calendar.getInstance());

    private static void seed(Context ctx, int st) {
        RosterDb.get(ctx).putDay("d", today, ShiftStore.encode(java.util.Arrays.asList(new int[]{0, 0, st, -1})));
    }

    private static Intent pre(long start, int pos, boolean test) {
        return new Intent(ctx(), Reminder.class).setAction(Reminder.ACT_PRE)
                .putExtra("k", today).putExtra("kind", 0).putExtra("h", 0).putExtra("lead", 60)
                .putExtra("pos", pos).putExtra("start", start).putExtra("test", test);
    }

    private static ShadowNotificationManager posted() {
        return Shadows.shadowOf((NotificationManager) ctx().getSystemService(Context.NOTIFICATION_SERVICE));
    }

    /**
     * One source of sound, never two. The screen plays the phone's alarm tone itself, so a notification that plays it
     * too is an echo of the same tone a beat apart - and a silent notification on a phone that will not show the
     * screen would be no alarm at all. Which one rings is decided at fire time from the phone's own answer.
     */
    @Test public void theScreenAndTheNotificationDoNotBothRing() {
        Context ctx = ctx();
        settings(ctx, "60");
        seed(ctx, 0);
        long start = 1797504000000L;
        new Reminder().onReceive(ctx, pre(start, 0, false));
        Reminder.awaitLast();
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification n = posted().getNotification(Reminder.preCode(start, 0, 0, 0));
        assertNotNull("the alert is posted", n);
        android.app.NotificationChannel ch = nm.getNotificationChannel(n.getChannelId());
        assertNotNull("on a channel", ch);
        boolean screen;
        try { screen = Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent(); }
        catch (Throwable t) { screen = true; }
        assertEquals("the channel the phone's own answer names", Reminder.alarmChannel(screen), n.getChannelId());
        if (screen) assertNull("the screen rings, so the channel is silent", ch.getSound());
        else assertNotNull("the screen cannot ring, so the channel plays the tone", ch.getSound());
    }

    @Test public void theShiftAlertIsAnAlarmThatAsksForTheScreen() {
        Context ctx = ctx();
        settings(ctx, "60");
        seed(ctx, 0);
        long start = 1797504000000L;
        new Reminder().onReceive(ctx, pre(start, 0, false));
        Reminder.awaitLast();
        Notification n = posted().getNotification(Reminder.preCode(start, 0, 0, 0));
        assertNotNull("the alert is posted", n);
        assertEquals("on the channel the phone's own answer names", expectedChannel(), n.getChannelId());
        assertEquals("and the system treats it as an alarm", Notification.CATEGORY_ALARM, n.category);
        assertNotNull("it asks for the screen", n.fullScreenIntent);
        assertTrue("and it stays until he answers it", (n.flags & Notification.FLAG_ONGOING_EVENT) != 0);
        assertTrue("with its own stop", n.actions != null && n.actions.length == 1
                && "وقف".contentEquals(n.actions[0].title));
    }

    /** The channel this phone's answer names: the silent one when the screen rings, the sounding one when it cannot. */
    private static String expectedChannel() {
        NotificationManager nm = (NotificationManager) ctx().getSystemService(Context.NOTIFICATION_SERVICE);
        return Reminder.alarmChannel(Reminder.screenCanRing(nm));
    }

    /**
     * The path where the notification is the one that rings - the phone will not show the screen - still plays the
     * phone's alarm tone, on the alarm stream, which is the one stream a phone on silent still plays.
     */
    @Test public void theAlarmsChannelPlaysOnTheAlarmStream() {
        Context ctx = ctx();
        android.app.NotificationChannel ch = Reminder.alarmChannelObject(false, "المنبه");
        assertEquals("the sounding channel", "pre_alarm", ch.getId());
        assertEquals("at high importance", NotificationManager.IMPORTANCE_HIGH, ch.getImportance());
        assertNotNull("with a sound", ch.getSound());
        assertNotNull("that belongs to the alarm stream, which is the one that sounds on silent",
                ch.getAudioAttributes());
        assertEquals("which is the alarm stream", AudioAttributes.USAGE_ALARM, ch.getAudioAttributes().getUsage());
    }

    /** The in-app test button goes down the same road: the same channel, the same screen. */
    @Test public void theTestButtonRingsTheSameWay() {
        Context ctx = ctx();
        settings(ctx, "60");
        seed(ctx, 0);
        new Reminder().onReceive(ctx, pre(1797504000000L, DataLayer.MAX_LEADS - 1, true));
        Reminder.awaitLast();
        Notification n = posted().getNotification(Reminder.TEST_CODE);
        assertNotNull("the test alert is posted", n);
        assertEquals("on the same channel", expectedChannel(), n.getChannelId());
        assertNotNull("and it asks for the screen too", n.fullScreenIntent);
    }

    /** A leave or an absence is still not an alert: the ring must not make the skip rules softer. */
    @Test public void aLeaveStillRingsNothing() {
        Context ctx = ctx();
        settings(ctx, "60");
        seed(ctx, ShiftStore.ST_LEAVE);
        new Reminder().onReceive(ctx, pre(1797504000000L, 0, false));
        Reminder.awaitLast();
        assertNull("a leave has no alarm", posted().getNotification(Reminder.preCode(1797504000000L, 0, 0, 0)));
        assertEquals("and nothing else was posted either", 0, posted().size());
    }

    /**
     * His addition of 1 January: stopping the sound must not throw the question away. The card stays in the shade
     * after «وقف» and after the five-minute self-stop, so the alert can still be answered from it.
     */
    @Test public void theCardStaysAfterTheRingStops() {
        Context ctx = ctx();
        settings(ctx, "60");
        seed(ctx, 0);
        long start = 1797504000000L;
        new Reminder().onReceive(ctx, pre(start, 0, false));
        Reminder.awaitLast();
        int id = Reminder.preCode(start, 0, 0, 0);
        assertNotNull("the card is up", posted().getNotification(id));
        Intent ring = AlarmActivity.ring(ctx, id, "عنوان", "نص");
        org.robolectric.android.controller.ActivityController<AlarmActivity> c =
                org.robolectric.Robolectric.buildActivity(AlarmActivity.class, ring).setup();
        AlarmActivity a = c.get();
        android.view.View stop = ((android.view.ViewGroup) a.findViewById(android.R.id.content)).getChildAt(0);
        stop = ((android.view.ViewGroup) stop).getChildAt(2);
        stop.performClick();
        assertNotNull("the card is still there after the sound stops", posted().getNotification(id));
        assertEquals("and the ringing screen is gone", true, a.isFinishing());
    }
}
