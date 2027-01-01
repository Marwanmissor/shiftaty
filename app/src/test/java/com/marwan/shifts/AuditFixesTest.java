package com.marwan.shifts;

import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.UserManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The defects the audit before 5.0.0 found, one short test each. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AuditFixesTest {

    @After public void after() {
        Reminder.awaitLast();
        Reminder.ringWaitMs = 4000L;
        TestClock.real();
    }

    private static Context ctx() { return RuntimeEnvironment.getApplication(); }

    private static MainActivity app(String hids) {
        MainActivity a = Beta1CountingTest.install(hids);
        RosterDb.wipeForTest(ctx());
        DataLayer.clearCaches();
        return a;
    }

    /** The phone is locked and the ring screen never comes up: the card is the one that rings, and keeps ringing. */
    @Config(sdk = 30)
    @Test public void anAlarmWhoseScreenNeverCameStillRings() {
        Context c = ctx();
        Loc.attach(c);
        Shadows.shadowOf((KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE)).setKeyguardLocked(true);
        Reminder.ringWaitMs = 10L;
        Reminder.ringAlarm(c, 501, "عنوان", "نص");
        Notification n = Shadows.shadowOf((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).getNotification(501);
        assertNotNull(n);
        assertEquals("the sounding channel", Reminder.CH_ALARM, n.getChannelId());
        assertTrue("until he stops it", (n.flags & Notification.FLAG_INSISTENT) != 0);
    }

    /** No tone on this phone can be played, and it still makes a sound. */
    @Test public void aPhoneWithNoToneStillSounds() {
        AlarmActivity.forget(502);
        Robolectric.buildActivity(AlarmActivity.class, AlarmActivity.ring(ctx(), 502, "t", "b")).setup();
        assertTrue(AlarmActivity.rang(502));
    }

    @Test public void stoppingAnOldCardLeavesTheRingingOneAlone() {
        AlarmActivity a = Robolectric.buildActivity(AlarmActivity.class, AlarmActivity.ring(ctx(), 22, "t", "b")).setup().get();
        new Reminder().onReceive(ctx(), new Intent(ctx(), Reminder.class).setAction(Reminder.ACT_STOP).putExtra("id", 11));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertFalse("another card's stop", a.isFinishing());
        new Reminder().onReceive(ctx(), new Intent(ctx(), Reminder.class).setAction(Reminder.ACT_STOP).putExtra("id", 22));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("its own", a.isFinishing());
    }

    /** A restart at one in the morning that no unlock follows: the rest alarm is booked again from its own copy. */
    @Test public void aLockedRestartKeepsTheRestAlarm() {
        TestClock.pin(TestClock.local(2030, Calendar.MAY, 15, 21, 0));
        MainActivity a = app("0");
        a.db().putRaw("d_2030-05-15", ShiftStore.encode(Arrays.asList(new int[]{1, 0, 0, 0})));
        NapAlarm.schedule(ctx());
        AlarmManager am = (AlarmManager) ctx().getSystemService(Context.ALARM_SERVICE);
        for (ShadowAlarmManager.ScheduledAlarm s : new java.util.ArrayList<>(Shadows.shadowOf(am).getScheduledAlarms()))
            if (s.operation != null) am.cancel(s.operation);
        Shadows.shadowOf((UserManager) ctx().getSystemService(Context.USER_SERVICE)).setUserUnlocked(false);
        try {
            new Reminder().onReceive(ctx(), new Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED));
            Reminder.awaitLast();
            assertEquals("booked from the copy", 1, locked(am));
        } finally {
            Shadows.shadowOf((UserManager) ctx().getSystemService(Context.USER_SERVICE)).setUserUnlocked(true);
        }
        NapAlarm.schedule(ctx());
        assertEquals("and it gives way to the full set after the unlock", 0, locked(am));
    }

    private static int locked(AlarmManager am) {
        int n = 0;
        for (ShadowAlarmManager.ScheduledAlarm s : Shadows.shadowOf(am).getScheduledAlarms())
            if (s.operation != null && RingMirror.ACT.equals(Shadows.shadowOf(s.operation).getSavedIntent().getAction())) n++;
        return n;
    }

    @Test public void aShiftThatEndsAtOneHasNoRest() {
        int was = ShiftStore.END_MIN[6];
        try {
            ShiftStore.END_MIN[6] = 25 * 60;
            assertFalse(NapAlarm.has(new int[]{6, 0, 0}));
        } finally { ShiftStore.END_MIN[6] = was; }
    }

    /** Three nights marked three ways are still three nights against one day shift. */
    @Test public void theMarksOnLastMonthDoNotSplitItsPattern() {
        MainActivity a = app("0");
        a.periodOffset = 1;
        Calendar c = DataLayer.dayCursor(PeriodCalc.start(a.today(), a.startDay(), 0));
        int wd = c.get(Calendar.DAY_OF_WEEK);
        int[][] rows = {{1, 0, 0}, {1, 0, ShiftStore.ST_LATE}, {1, 0, 0, 0}, {0, 0, 0}};
        for (int[] r : rows) {
            a.db().putRaw("d_" + MainActivity.key(c), ShiftStore.encode(Arrays.asList(r)));
            c.add(Calendar.DAY_OF_MONTH, 7);
        }
        DataLayer.clearCaches();
        int seen = 0;
        for (CopyPrev.Pair p : new CopyPrev(a).pairs(new HashSet<>(Arrays.asList(0))))
            if (p.dst.get(Calendar.DAY_OF_WEEK) == wd) { seen++; assertEquals("the night", 1, p.shifts.get(0)[0]); }
        assertTrue(seen > 0);
    }

    @Test public void aRestoredHospitalIsNotLeftAsATrack() throws Exception {
        MainActivity a = app("0,1");
        JSONObject doc = new JSONObject(ExportLayer.backupJson(ctx())).getJSONObject("data");
        a.sp.edit().putInt("hp1", 0).putString("tn1", "تاني").commit();
        a.hidsC = null;
        a.applyBackup(doc);
        assertFalse(a.isTrack(1));
        assertEquals(2, a.hospitals().size());
    }

    @Test public void theWidgetFallsBackToTheFirstRosterLikeTheApp() {
        SharedPreferences sp = ctx().getSharedPreferences("shifts", 0);
        sp.edit().clear().putString("hids", "0").putInt("hr0", 1).putInt("roster", 2).commit();
        assertTrue(DataLayer.onScreenMask(sp)[0]);
    }

    @Test public void aRestDayIsNotAShiftAtHospitalZero() {
        MainActivity a = app("0");
        int t = a.addTrack(0);
        a.db().putRaw("d_2026-12-15", ShiftStore.encode(Arrays.asList(new int[]{3, 0, 0}, new int[]{1, t, 0})));
        assertNull(a.db().moveHospital(t, 0));
    }

    @Test public void anAnswerFromTheShadeSurvivesAnOpenSheet() {
        MainActivity a = app("0,1");
        String k = MainActivity.key(a.today());
        a.db().putRaw("d_" + k, "10");
        DataLayer.clearCaches();
        List<int[]> open = a.shiftsOn(k);
        Reminder.writeStatus(a, k, 1, 0, ShiftStore.ST_LATE);
        a.editShift(k, open, open.get(0), x -> ShiftStore.withNap(x, 1));
        int[] now = a.shiftsOn(k).get(0);
        assertEquals("the answer stays", ShiftStore.ST_LATE, now[2]);
        assertEquals("beside what the sheet wrote", 1, ShiftStore.napOf(now));
    }

    /** April 2026 loses an hour in Cairo, and the walk from midnight used to stop on the 29th. */
    @Test public void theLastDayOfAprilIsCounted() {
        TimeZone was = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Africa/Cairo"));
        try {
            TestClock.pin(TestClock.local(2026, Calendar.APRIL, 10, 12, 0));
            MainActivity a = app("0,1");
            a.db().putRaw("d_2026-04-30", "00,01");
            DataLayer.clearCaches();
            assertTrue(a.clashOn("2026-04-30"));
            View card = a.ex.fatigueCard(a.periodStart(), a.periodEnd());
            assertNotNull(card);
            StringBuilder b = new StringBuilder();
            read(card, b);
            assertTrue(b.toString(), b.toString().contains(Loc.s(R.string.clash) + " (" + MainActivity.ar(1) + ")"));
        } finally { TimeZone.setDefault(was); }
    }

    private static void read(View v, StringBuilder b) {
        if (v instanceof TextView) b.append(((TextView) v).getText()).append('\n');
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) read(((ViewGroup) v).getChildAt(i), b);
    }
}
