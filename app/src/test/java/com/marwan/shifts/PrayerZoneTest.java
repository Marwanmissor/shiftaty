package com.marwan.shifts;

import android.app.AlarmManager;
import android.content.Context;
import java.util.Calendar;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

/**
 * The prayer times are Cairo wall-clock. Read against the phone's zone they moved with the phone: a phone set to
 * another timezone booked its prayer alerts at the wrong absolute moment, and the countdown followed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class PrayerZoneTest {

    @Test public void theAlertsLandOnCairoWallClock() throws Exception {
        TimeZone before = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"));
            Sync.OFF = true;
            Context c = RuntimeEnvironment.getApplication();
            android.content.SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
            sp.edit().clear().commit();

            // three Cairo days of times, written the way the source writes them
            JSONObject root = new JSONObject();
            for (int d = 0; d < 3; d++) {
                Calendar day = Reminder.cairoDay(d);
                String month = PrayerCache.key(day).substring(0, 7);
                JSONObject m = root.optJSONObject(month);
                if (m == null) { m = new JSONObject(); root.put(month, m); }
                m.put(PrayerCache.key(day), new JSONArray(new String[]{"12:00", "13:00", "14:00", "15:00", "16:00"}));
            }
            sp.edit().putString(PrayerCache.K_CACHE, root.toString()).commit();

            Reminder.schedulePrayers(c);

            // tomorrow's noon, not today's: a time already past is never booked, so today's noon made this test
            // pass before noon in Cairo and fail after it
            Calendar noon = Reminder.cairoDay(1);
            noon.set(Calendar.HOUR_OF_DAY, 12);
            long want = noon.getTimeInMillis();
            ShadowAlarmManager sam = Shadows.shadowOf((AlarmManager) c.getSystemService(Context.ALARM_SERVICE));
            boolean found = false;
            for (ShadowAlarmManager.ScheduledAlarm a : sam.getScheduledAlarms()) {
                if (Math.abs(a.triggerAtTime - want) < 1000) found = true;
            }
            assertTrue("an alarm is booked for Cairo noon, not London noon", found);
        } finally {
            TimeZone.setDefault(before);
        }
    }
}
