package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.ArrayList;
import java.util.Calendar;

/**
 * Muse's finding 14: the attendance question was booked only by the daily pass and the full refresh, so a shift he
 * entered in the evening got no question the next morning. The save path books it too now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AskOnSaveTest {
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }

    private static boolean askBooked(MainActivity a) {
        ShadowAlarmManager am = Shadows.shadowOf((AlarmManager) a.getSystemService(Context.ALARM_SERVICE));
        for (ShadowAlarmManager.ScheduledAlarm al : am.getScheduledAlarms()) {
            Intent in = Shadows.shadowOf(al.operation).getSavedIntent();
            if (in != null && Reminder.ACT_ASK.equals(in.getAction())) return true;
        }
        return false;
    }

    @Test public void theBookingItselfBooksSomething() throws Exception {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        a.sp.edit().putBoolean("askShift", true).commit();
        Calendar tmr = (Calendar) a.today().clone();
        tmr.add(Calendar.DAY_OF_MONTH, 1);
        // the app's own save: the two-argument call is the one the day sheet uses, and it is the one that re-arms
        a.saveShifts(MainActivity.key(tmr), new ArrayList<>(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        Reminder.scheduleAsk(a);
        assertTrue("a direct booking books the question", askBooked(a));
    }

    @Test public void savingAShiftBooksTheQuestion() throws Exception {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        a.sp.edit().putBoolean("askShift", true).putBoolean("remind", false).commit();
        Calendar tmr = (Calendar) a.today().clone();
        tmr.add(Calendar.DAY_OF_MONTH, 1);
        // the app's own save: the two-argument call is the one the day sheet uses, and it is the one that re-arms
        a.saveShifts(MainActivity.key(tmr), new ArrayList<>(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        // the booking runs on the app's one background thread: a no-op submitted after the save runs after it, so
        // waiting for it to finish is waiting for the booking rather than for a duration
        DataLayer.WORK.submit(() -> { }).get(10, java.util.concurrent.TimeUnit.SECONDS);
        assertTrue("the save booked the attendance question", askBooked(a));
    }
}
