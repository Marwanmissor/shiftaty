package com.marwan.shifts;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Arrays;
import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The rest inside a night: who is asked, when the alarm rings, and that a changed answer moves it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NapAlarmTest {

    private static final int DAY = 0, NIGHT = 1, X = 2;
    private MainActivity a;
    private Calendar today;
    private String key;

    @Before public void open() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        today = Calendar.getInstance();
        today.setTimeInMillis(TestClock.MID_MONTH);
        key = MainActivity.key(today);
    }

    @After public void realClock() { TestClock.real(); }

    private static Context ctx() { return RuntimeEnvironment.getApplication(); }

    private void shift(int kind, int status, int nap) {
        a.db().putRaw("d_" + key, ShiftStore.encode(Arrays.asList(new int[]{kind, 0, status, nap})));
        DataLayer.clearCaches();
        NapAlarm.schedule(ctx());
    }

    /** When the alarm with this action is booked for, or 0. */
    private static long booked(String action) {
        AlarmManager am = (AlarmManager) ctx().getSystemService(Context.ALARM_SERVICE);
        for (ShadowAlarmManager.ScheduledAlarm s : Shadows.shadowOf(am).getScheduledAlarms()) {
            Intent in = s.operation == null ? null : Shadows.shadowOf(s.operation).getSavedIntent();
            if (in != null && action.equals(in.getAction())) return in.getLongExtra("at", 0L);
        }
        return 0L;
    }

    @Test public void aNightWithNoAnswerIsAskedAndADayIsNot() {
        shift(NIGHT, 0, -1);
        assertEquals("asked at half past eight", TestClock.local(2026, Calendar.MAY, 15, 20, 30), booked(NapAlarm.ACT_ASK));
        assertEquals("nothing rings before he answers", 0L, booked(NapAlarm.ACT_WAKE));
        shift(DAY, 0, -1);
        assertEquals("a day shift has no rest to ask about", 0L, booked(NapAlarm.ACT_ASK));
        shift(X, 0, -1);
        assertTrue("twenty four hours run through the night", booked(NapAlarm.ACT_ASK) > 0);
        shift(NIGHT, ShiftStore.ST_LEAVE, -1);
        assertEquals("a night he took off is not asked about", 0L, booked(NapAlarm.ACT_ASK));
    }

    @Test public void theAlarmRingsAtTheEndOfTheHalfHePicked() {
        shift(NIGHT, 0, 0);
        assertEquals("three in the morning", TestClock.local(2026, Calendar.MAY, 16, 3, 0), booked(NapAlarm.ACT_WAKE));
        assertEquals("and no question is left", 0L, booked(NapAlarm.ACT_ASK));
        shift(NIGHT, 0, 1);
        assertEquals("moved to six", TestClock.local(2026, Calendar.MAY, 16, 6, 0), booked(NapAlarm.ACT_WAKE));
        shift(NIGHT, 0, -1);
        assertEquals("taken back", 0L, booked(NapAlarm.ACT_WAKE));
    }

    @Test public void afterMidnightTheAlarmOfTheRunningNightStands() {
        shift(NIGHT, 0, 0);
        TestClock.pin(TestClock.local(2026, Calendar.MAY, 16, 1, 0));
        NapAlarm.schedule(ctx());
        assertEquals(TestClock.local(2026, Calendar.MAY, 16, 3, 0), booked(NapAlarm.ACT_WAKE));
    }

    @Test public void theTapOnTheQuestionWritesTheShiftAndBooksTheAlarm() {
        shift(NIGHT, 0, -1);
        NapAlarm.answer(ctx(), key, NIGHT, 0, 0);
        assertEquals("written on the shift", 0, ShiftStore.napOf(Reminder.shifts(ctx(), a.sp, key).get(0)));
        assertEquals(TestClock.local(2026, Calendar.MAY, 16, 3, 0), booked(NapAlarm.ACT_WAKE));
    }

    @Test public void theSwitchTakesBothAway() {
        shift(NIGHT, 0, 0);
        a.sp.edit().putBoolean(NapAlarm.K_ON, false).commit();
        NapAlarm.schedule(ctx());
        assertEquals(0L, booked(NapAlarm.ACT_WAKE));
        assertFalse(NapAlarm.on(a.sp));
    }
}
