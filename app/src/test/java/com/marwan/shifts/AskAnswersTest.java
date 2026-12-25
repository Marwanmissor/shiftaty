package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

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
 * The shift notification's three answers (his list of 24 December, item 4).
 *
 * The shift has five answers and a notification shows three, so the three are the ones he would give from the lock
 * screen: on time, late, absent. This holds the three, their order, and that the first one records «في الميعاد» -
 * which writes no status, only the answer flag.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AskAnswersTest {

    /** Read once per test: the key was computed at every call, so a test that crossed midnight asked about one day
     *  and answered on another (clock sweep, 26 December). */
    private String today;

    @org.junit.Before public void pinTheDay() {
        today = MainActivity.key(Calendar.getInstance());
    }

    private String todayKey() {
        return today;
    }

    @Test public void theNotificationCarriesThreeAnswers() {
        Context ctx = RuntimeEnvironment.getApplication();
        Loc.attach(ctx);
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().putString("hids", "0").commit();
        Shadows.shadowOf((android.app.Application) ctx)
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        Reminder.notifyAsk(ctx, todayKey(), 0, 0);
        ShadowNotificationManager nm = Shadows.shadowOf((android.app.NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE));
        List<Notification> all = nm.getAllNotifications();
        assertEquals("one question is posted", 1, all.size());
        Notification n = all.get(0);
        assertEquals("three answers", 3, n.actions.length);
        assertEquals("on time first", "في الميعاد", n.actions[0].title.toString());
        assertEquals("then late", "اتأخرت", n.actions[1].title.toString());
        assertEquals("then absent", "غياب", n.actions[2].title.toString());
    }

    @Test public void theFirstAnswerRecordsOnTime() {
        Context ctx = RuntimeEnvironment.getApplication();
        Loc.attach(ctx);
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().putString("hids", "0").commit();
        String key = todayKey();
        // a day with one shift on it
        RosterDb.get(ctx).putDay("d", key, ShiftStore.encode(java.util.Collections.singletonList(new int[]{0, 0})));
        Reminder.markShift(ctx, key, 0, 0, 0);
        List<int[]> after = ShiftStore.parseAll(RosterDb.get(ctx).getDay("d", key));
        assertEquals("the shift is still there", 1, after.size());
        assertTrue("and it is answered", ShiftStore.answered(after.get(0)));
        assertEquals("with no status at all: on time is the absence of a mark", 0, after.get(0)[2]);
    }
}
