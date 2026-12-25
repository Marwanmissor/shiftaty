package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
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
import java.util.LinkedHashMap;

/**
 * A month of prayer times that arrives changes three things: the cache, the alarms booked from it, and the widget
 * that prints the next prayer out of it. The widget was the one left out, so it kept the old figure until its own
 * tick — the 14:45 against 14:43 Gemini measured on one phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetAfterCacheTest {

    static String hm(int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        return String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    /** Tomorrow's five times, always ahead of the clock, so the alarms are booked whatever hour this runs at. */
    static LinkedHashMap<String, String[]> tomorrow() {
        Calendar d = Reminder.cairoDay(1);
        String[] t = new String[5];
        for (int i = 0; i < 5; i++) t[i] = hm(10 + i * 20);
        LinkedHashMap<String, String[]> one = new LinkedHashMap<>();
        one.put(PrayerCache.key(d), t);
        return one;
    }

    static int booked(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return Shadows.shadowOf(am).getScheduledAlarms().size();
    }

    @Test public void aMonthThatArrivesStoresBooksAndRedrawsTheWidget() {
        RosterDb.reset();
        Sync.OFF = true;
        Context app = RuntimeEnvironment.getApplication();
        SharedPreferences sp = Sync.sp(app);
        sp.edit().clear().commit();
        LinkedHashMap<String, String[]> m = tomorrow();
        String month = m.keySet().iterator().next().substring(0, 7);
        int before = ShiftWidget.refreshes;

        Sync.applyMonth(app, sp, month, m);

        assertTrue("the month is in the cache", PrayerCache.covers(sp, month) || PrayerCache.day(sp, m.keySet().iterator().next()) != null);
        assertTrue("the alarms are booked from it: " + booked(app), booked(app) > 0);
        assertEquals("and the widget was asked to redraw exactly once", before + 1, ShiftWidget.refreshes);
    }
}
