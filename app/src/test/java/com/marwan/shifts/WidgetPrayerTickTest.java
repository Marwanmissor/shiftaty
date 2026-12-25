package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Calendar;

/**
 * The widget's «next prayer» line is a clock reading, and nothing redrew the widget when a prayer passed: the system's
 * own update is half an hour away at best and can be deferred, so the line kept naming a prayer that had already gone
 * (the review's claim, checked against the code on 24 December).
 *
 * The fix is a redraw booked for the moment the line stops being true, not a change to the calculation.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetPrayerTickTest {

    private static void putDay(SharedPreferences sp, String dayKey, String[] t) {
        java.util.LinkedHashMap<String, String[]> one = new java.util.LinkedHashMap<>();
        one.put(dayKey, t);
        PrayerCache.save(sp, dayKey.substring(0, 7), one);
        if (PrayerCache.day(sp, dayKey) == null)
            throw new AssertionError("the day did not land in the cache: " + sp.getString(PrayerCache.K_CACHE, ""));
    }

    private static String hm(int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        return String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    private SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    /**
     * The redraw lands on the first prayer still ahead of the clock.
     *
     * The fixture starts ten minutes ahead and steps twenty at a time, so after 23:49 the list wraps past midnight and
     * nothing is left ahead today. The expectation is worked out from the same rule the widget applies, so the test
     * holds at every minute of the day instead of turning red at 23:50 (clock sweep, 26 December).
     */
    @Test public void theTickIsTheNextPrayerStillAhead() {
        SharedPreferences sp = sp();
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int base = nowMin + 10;
        String[] t = new String[5];
        for (int i = 0; i < 5; i++) t[i] = hm(base + i * 20);
        putDay(sp, PrayerCache.key(now), t);

        int ahead = -1;
        for (int i = 0; i < 5 && ahead < 0; i++) {
            int m = ((base + i * 20) % 1440 + 1440) % 1440;
            if (m > nowMin) ahead = m;
        }
        Calendar want = Calendar.getInstance(Reminder.CAIRO);
        if (ahead < 0) {
            want.add(Calendar.DAY_OF_MONTH, 1);     // wrapped past midnight: the widget books the next day's first
            want.set(Calendar.HOUR_OF_DAY, 0);
            want.set(Calendar.MINUTE, 1);
            want.set(Calendar.SECOND, 0);
        } else {
            want.set(Calendar.HOUR_OF_DAY, ahead / 60);
            want.set(Calendar.MINUTE, ahead % 60);
            want.set(Calendar.SECOND, 5);
        }
        want.set(Calendar.MILLISECOND, 0);
        assertEquals("the redraw is booked for the prayer that is still ahead, or the next day when none is",
                want.getTimeInMillis(), ShiftWidget.nextTickAt(sp));
    }

    /** The day's last prayer gone: the redraw is midnight, whatever minute the test runs at. */
    @Test public void afterTheLastPrayerTheTickIsTomorrow() {
        SharedPreferences sp = sp();
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        String[] t = new String[5];
        // nothing after the clock: at midnight itself that means the day's own first minute, which is not "ahead"
        for (int i = 0; i < 5; i++) t[i] = hm(Math.max(0, nowMin - (5 - i) * 20));
        putDay(sp, PrayerCache.key(now), t);
        Calendar want = Calendar.getInstance(Reminder.CAIRO);
        want.add(Calendar.DAY_OF_MONTH, 1);
        want.set(Calendar.HOUR_OF_DAY, 0);
        want.set(Calendar.MINUTE, 1);
        want.set(Calendar.SECOND, 0);
        want.set(Calendar.MILLISECOND, 0);
        assertEquals("with every prayer gone the line switches at midnight, so the redraw is booked there",
                want.getTimeInMillis(), ShiftWidget.nextTickAt(sp));
    }

    /**
     * The day that ends at midnight, on purpose: the last prayer at 23:59 and the next day's first at 00:01.
     *
     * Before 23:59 the redraw is that last prayer; from 23:59 on there is nothing left in the day and it is tomorrow's
     * first minute. Both answers are worked out from the clock, so neither can go stale.
     */
    @Test public void aDayThatEndsAtMidnight() {
        SharedPreferences sp = sp();
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        putDay(sp, PrayerCache.key(now), new String[]{"23:59", "00:01", "00:30", "03:00", "04:30"});
        Calendar want = Calendar.getInstance(Reminder.CAIRO);
        if (nowMin < 1439) {
            want.set(Calendar.HOUR_OF_DAY, 23);
            want.set(Calendar.MINUTE, 59);
            want.set(Calendar.SECOND, 5);
        } else {
            want.add(Calendar.DAY_OF_MONTH, 1);
            want.set(Calendar.HOUR_OF_DAY, 0);
            want.set(Calendar.MINUTE, 1);
            want.set(Calendar.SECOND, 0);
        }
        want.set(Calendar.MILLISECOND, 0);
        assertEquals("the last prayer of the day, or the next day's first once it has gone",
                want.getTimeInMillis(), ShiftWidget.nextTickAt(sp));
    }

    @Test public void theRedrawIsActuallyBooked() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = sp();
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int base = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) + 10;
        String[] t = new String[5];
        for (int i = 0; i < 5; i++) t[i] = hm(base + i * 20);
        putDay(sp, PrayerCache.key(now), t);
        ShadowAlarmManager sam = Shadows.shadowOf((AlarmManager) c.getSystemService(Context.ALARM_SERVICE));
        ShiftWidget.scheduleTick(c);
        ShadowAlarmManager.ScheduledAlarm a = sam.getNextScheduledAlarm();
        assertNotNull("the widget books its own redraw", a);
        assertTrue("at the moment the line goes stale, not half an hour later",
                Math.abs(a.triggerAtTime - ShiftWidget.nextTickAt(sp)) < 1000);
    }
}
