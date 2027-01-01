package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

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
import org.robolectric.shadows.ShadowNotificationManager;

import java.util.Calendar;
import java.util.List;

/**
 * A pre-shift card is posted under the code its alarm was booked with (the beta4 work order, item 5).
 *
 * The alarm carried one code and the card was posted under a second copy of the formula, which drifted the day the
 * code changed: a second alert replaced the first one's card, and cancelling an alarm left the card behind.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PreNotificationCodeTest {

    /**
     * Nothing the receiver started may outlive the test that started it: the work is on its own thread, and a write
     * that lands after this class's own wipe is a row the next class reads and did not put there.
     */
    @org.junit.After public void drainTheReceiver() { Reminder.awaitLast(); }


    private static Context ctx() {
        Context c = RuntimeEnvironment.getApplication();
        // the card is only posted with the permission on and notifications enabled, which is the state a phone is
        // in when he actually gets one
        org.robolectric.Shadows.shadowOf((android.app.Application) c)
                .grantPermissions("android.permission.POST_NOTIFICATIONS");
        Shadows.shadowOf((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).setNotificationsEnabled(true);
        return c;
    }

    /** The day the fixture is about, read once: the seed and the intent used to read the clock separately. */
    private static String today;

    @org.junit.Before public void pinTheDay() {
        today = DataLayer.key(Calendar.getInstance());
    }

    /** The alarm reads the day again when it fires, and a day with no shift on it is skipped. */
    private void seedTodayShift(Context ctx, int kind, int h) {
        String k = today;
        RosterDb db = RosterDb.get(ctx);
        db.putDay("d", k, ShiftStore.encode(java.util.Arrays.asList(new int[]{kind, h, 0, -1})));
    }

    private static Intent pre(long start, int kind, int h, int pos) {
        return new Intent(ctx(), Reminder.class).setAction(Reminder.ACT_PRE)
                .putExtra("k", today)
                .putExtra("kind", kind).putExtra("h", h).putExtra("lead", 60)
                .putExtra("pos", pos).putExtra("start", start);
    }

    private static ShadowNotificationManager posted() {
        return Shadows.shadowOf((NotificationManager) ctx().getSystemService(Context.NOTIFICATION_SERVICE));
    }

    @Test public void theCardCarriesTheAlarmsOwnCode() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("leadList", "60").commit();
        seedTodayShift(ctx, 0, 0);
        long start = 1797504000000L;   // 2026-12-17 08:00 UTC
        new Reminder().onReceive(ctx, pre(start, 0, 0, 1));
        Reminder.awaitLast();
        ShadowNotificationManager nm = posted();
        assertEquals("one card is posted", 1, nm.size());
        assertNotNull("under the code the alarm was booked with",
                nm.getNotification(Reminder.preCode(start, 0, 0, 1)));
    }

    @Test public void twoAlertsDoNotShareACard() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("leadList", "60,120").commit();
        seedTodayShift(ctx, 0, 0);
        long start = 1797504000000L;
        new Reminder().onReceive(ctx, pre(start, 0, 0, 0));
        Reminder.awaitLast();
        new Reminder().onReceive(ctx, pre(start, 0, 0, 1));
        Reminder.awaitLast();
        ShadowNotificationManager nm = posted();
        assertEquals("two alerts, two cards", 2, nm.size());
        assertNotNull("the first alert's card", nm.getNotification(Reminder.preCode(start, 0, 0, 0)));
        assertNotNull("and the second's, not on top of it", nm.getNotification(Reminder.preCode(start, 0, 0, 1)));
    }

    @Test public void theTestAlertKeepsItsOwnCode() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0").putString("h0", "مستشفى أ").putString("leadList", "60").commit();
        seedTodayShift(ctx, 0, 0);
        Intent in = pre(1797504000000L, 0, 0, 0).putExtra("test", true);
        new Reminder().onReceive(ctx, in);
        Reminder.awaitLast();
        ShadowNotificationManager nm = posted();
        assertEquals("the test alert is one card", 1, nm.size());
        assertNotNull("under the test code, apart from any real alert", nm.getNotification(Reminder.TEST_CODE));
    }

    @Test public void theShiftAlertsSwitchKeepsTheListItWasGiven() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ")
                .putString("leadList", "120,240").commit();
        // the rule the settings row now shares with the first run: off keeps the list, on gives it back
        a.sp.edit().putString(SetupScreen.LEAD_KEPT, SetupScreen.csvOf(a.leadList())).apply();
        a.setLeadList(new int[0]);
        assertTrue("off means no alerts", a.leadList().length == 0);
        int[] back = SetupScreen.leadsFromCsv(a.sp.getString(SetupScreen.LEAD_KEPT, ""));
        a.setLeadList(back.length > 0 ? back : new int[]{720});
        assertEquals("and on gives back the two he had", 2, a.leadList().length);
        assertTrue("with their own leads", java.util.Arrays.toString(a.leadList()).contains("120"));
    }
}
