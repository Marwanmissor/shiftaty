package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;

/**
 * A month of prayer times arriving rebooks what depends on it. The adhkar reminders are fixed times inside the day
 * but they hang off the prayer times the app knows, and a new month replaced those times without rebooking them, so
 * the morning and evening adhkar stayed on the month before's clock until something else happened to reschedule.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MonthRebooksAzkarTest {

    @Before public void allowNotifications() {
        Shadows.shadowOf((android.app.Application) RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
    }

    private int booked(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return Shadows.shadowOf(am).getScheduledAlarms().size();
    }

    @Test public void aNewMonthsTimesRebookTheAdhkar() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().putBoolean(AzkarNotif.ON, true).commit();
        int before = booked(c);
        Sync.applyMonth(c, sp, "2026-05", new LinkedHashMap<String, String[]>());
        assertTrue("the adhkar are booked with the new month (" + before + " -> " + booked(c) + ")",
                booked(c) > before);
    }
}
