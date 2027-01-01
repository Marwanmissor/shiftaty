package com.marwan.shifts;

import android.app.NotificationManager;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The shift-start question: it is asked once per shift, and the tap records the answer through the same row the
 * status buttons write. Nothing here goes through a second way of saving attendance.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class AskNotifyTest {
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        // the file and the parsed rows with it: reset() closes the handle and keeps the file, so on CI - where the
        // whole suite shares one JVM - a day another class had written was still in this period, and «leave stays in
        // the roster» read 2 where it expected 1 (main's run on 27bb51d0, test report)
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(a.getApplication()).grantPermissions("android.permission.POST_NOTIFICATIONS");
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور")
                .putInt("htu_0", 12).putBoolean("askShift", true).commit();
        a.hidsC = null;
    }

    private String paintToday(int kind) {
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, 0);
        a.saveShifts(k, l);
        return k;
    }

    private int notifications() {
        NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        return Shadows.shadowOf(nm).size();
    }

    @Test public void theQuestionIsBookedHalfAnHourBeforeTheShift() {
        // tomorrow's night shift: the alarm must be set for thirty minutes before its start, not for the start
        Calendar tm = (Calendar) a.today().clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        String k = a.key(tm);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);   // night, 20:00
        a.saveShifts(k, l);
        Reminder.scheduleAsk(a);
        android.app.AlarmManager am = (android.app.AlarmManager) a.getSystemService(Context.ALARM_SERVICE);
        Calendar want = (Calendar) tm.clone();
        want.set(Calendar.HOUR_OF_DAY, 20);
        want.set(Calendar.MINUTE, 0);
        want.set(Calendar.SECOND, 0);
        want.set(Calendar.MILLISECOND, 0);
        long target = want.getTimeInMillis() - 30 * 60000L;
        boolean found = false;
        for (Object o : Shadows.shadowOf(am).getScheduledAlarms()) {
            if (((android.app.AlarmManager.AlarmClockInfo) null) != null) break;
            if (((org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm) o).triggerAtTime == target) found = true;
        }
        assertTrue("an alarm is set thirty minutes before the shift starts", found);
    }

    @Test public void theQuestionIsAskedOnceForOneShift() {
        String k = paintToday(0);
        Reminder.notifyAsk(a, k, 0, 0);
        assertEquals("one notification for the shift", 1, notifications());
        Reminder.notifyAsk(a, k, 0, 0);
        assertEquals("and never a second one for the same shift", 1, notifications());
    }

    @Test public void aTapRecordsThroughTheSameRowTheButtonsWrite() {
        String k = paintToday(0);
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_EARLY);
        int[] row = null;
        for (int[] x : a.shiftsOn(k)) if (x[0] == 0 && x[1] == 0) row = x;
        assertTrue("the shift is still on the day", row != null);
        // the day itself in the message: this one failed on CI holding 32 where it expected 1, and the message could
        // not say what the row was or whether the wipe had happened
        assertEquals("the early mark is on the same row the status button would set, day="
                        + RosterDb.get(a).getDay("d", k) + " rows=" + RosterDb.countForTest(a),
                ShiftStore.ST_EARLY, row[2]);
        Attendance at = Attendance.of(a, PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today()), 0);
        assertEquals("one day shift is one shift of twelve", 1.0, at.roster, 0.0001);
    }

    @Test public void notGoingIsAbsentAndLeavesTheRoster() {
        String k = paintToday(0);
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_ABSENT);
        Attendance at = Attendance.of(a, PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today()), 0);
        assertEquals("the shift stays in the roster", 1.0, at.roster, 0.0001);
        assertEquals("and is not attended", 0.0, at.attended, 0.0001);
    }

    @Test public void onTimeClearsTheMarkInsteadOfAddingOne() {
        String k = paintToday(0);
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_EARLY);
        Reminder.markShift(a, k, 0, 0, 0);
        int[] row = null;
        for (int[] x : a.shiftsOn(k)) if (x[0] == 0 && x[1] == 0) row = x;
        assertTrue(row != null);
        assertEquals("on time leaves no mark at all", 0, row[2]);
    }

    @Test public void onTimeOnTheScreenClearsTheSameWayAsTheNotification() {
        String k = paintToday(0);
        a.qk.toggleStatus(a.today(), k, 0, 0, ShiftStore.ST_EARLY);
        int[] row = null;
        for (int[] x : a.shiftsOn(k)) if (x[0] == 0 && x[1] == 0) row = x;
        assertEquals("the early chip marks it", ShiftStore.ST_EARLY, row[2]);
        a.qk.clearStatus(a.today(), k, 0, 0);
        row = null;
        for (int[] x : a.shiftsOn(k)) if (x[0] == 0 && x[1] == 0) row = x;
        assertEquals("and on time clears it, the same way the notification does", 0, row[2]);
    }

    /**
     * An answer is final: three actions, no undo. A tap that landed wrong is fixed from the day sheet like any other
     * attendance, which is what he asked for, so nothing is posted back at him after he answers.
     */
    @Test public void anAnswerIsFinalAndNothingIsOfferedBack() {
        String k = paintToday(0);
        a.sp.edit().putString("hids", "0").apply();
        int before = notifications();
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_EARLY);
        assertEquals("the answer is on the row, day=" + RosterDb.get(a).getDay("d", k)
                        + " rows=" + RosterDb.countForTest(a),
                ShiftStore.ST_EARLY, Reminder.statusOf(a, k, 0, 0));
        assertEquals("and no second notification follows it", before, notifications());
        // the three answers the notification carries, and nothing else
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_EARLY);
        assertEquals("a second tap on the same answer clears it, as it always did", 0, Reminder.statusOf(a, k, 0, 0));
    }

    /**
     * Reviewer item 2: the T-30 question keeps its three answers, and a status change made AFTER the answer sticks
     * and moves the counts. He answers «بدري» from the notification, then changes his mind on the day screen: the row
     * must hold the new status and the attendance must read it, not the answer that came first.
     */
    @Test public void aStatusChangeAfterTheAnswerSticksAndTheCountsUseIt() {
        // the day shift starts at midnight here: «attended» counts a shift that has begun, and with the real 08:00
        // start this passed every afternoon and failed after midnight, in CI and here alike
        a.sp.edit().putInt("st_0", 0).apply();
        MainActivity.applyTimes(a.sp);
        String k = paintToday(0);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_EARLY);
        assertEquals("the answer from the notification is on the row", ShiftStore.ST_EARLY,
                Reminder.statusOf(a, k, 0, 0));
        assertEquals("and the day counts as attended", 1.0, Attendance.of(a, g, 0).attended, 0.0001);

        // the same call the day screen's chip makes
        a.qk.toggleStatus(a.today(), k, 0, 0, ShiftStore.ST_LEAVE);
        assertEquals("the later change replaced the answer", ShiftStore.ST_LEAVE, Reminder.statusOf(a, k, 0, 0));
        assertTrue("and it is in the stored day: " + RosterDb.get(a).getDay("d", k),
                RosterDb.get(a).getDay("d", k).contains(String.valueOf(ShiftStore.ST_LEAVE)));
        PeriodAgg g2 = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        // the day itself in the message: this assertion has failed twice on CI with a row that held something the
        // test did not put there, and the message could not say what
        assertEquals("leave stays in the roster, day=" + RosterDb.get(a).getDay("d", k)
                        + " rows=" + RosterDb.countForTest(a)
                        + " hours0=" + MainActivity.KIND_HOURS[0] + " unit0=" + a.unitOf(0),
                1.0, Attendance.of(a, g2, 0).roster, 0.0001);
        assertEquals("and is never attended", 0.0, Attendance.of(a, g2, 0).attended, 0.0001);

        // back to on time from the screen: the mark clears and the day is attended again
        a.qk.clearStatus(a.today(), k, 0, 0);
        assertEquals("the mark is cleared", 0, Reminder.statusOf(a, k, 0, 0));
        PeriodAgg g3 = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("and the day counts again", 1.0, Attendance.of(a, g3, 0).attended, 0.0001);
    }

    @Test public void theAnswerSurvivesInTheDayString() {
        String k = paintToday(0);
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_LEAVE);
        String raw = RosterDb.get(a).getDay("d", k);
        assertTrue("leave is in the stored day: " + raw, raw.contains(String.valueOf(ShiftStore.ST_LEAVE)));
    }
}
