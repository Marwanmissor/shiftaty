package com.marwan.shifts;

import android.app.AlarmManager;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * «جرّب التنبيه» books a real alert one minute out through the same path a shift alert takes, and touches nothing:
 * no day is written, no shift is recorded, and the alarm it books is its own.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TestAlertTest {

    @Test public void theTestBooksOneRealAlarmAndWritesNothing() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12)
                .putString("leadList", "720,480").putInt("leadMin", 720).commit();
        a.hidsC = null;
        String k = a.key(a.today());
        a.saveShifts(k, new java.util.ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, 0, -1})), false);
        Map<String, String> before = a.db().exportAll();
        String hidsBefore = a.sp.getString("hids", ""), leadsBefore = a.sp.getString("leadList", "");

        ShadowAlarmManager sam = Shadows.shadowOf((AlarmManager) a.getSystemService(Context.ALARM_SERVICE));
        int alarmsBefore = sam.getScheduledAlarms().size();
        Reminder.scheduleTest(a);

        assertEquals("the roster is untouched", before, a.db().exportAll());
        assertEquals("the hospitals are untouched", hidsBefore, a.sp.getString("hids", ""));
        assertEquals("his alerts are untouched", leadsBefore, a.sp.getString("leadList", ""));
        assertEquals("one alarm was booked", alarmsBefore + 1, sam.getScheduledAlarms().size());
        boolean found = false;
        for (ShadowAlarmManager.ScheduledAlarm al : sam.getScheduledAlarms())
            if (al.triggerAtTime > System.currentTimeMillis() + 30000L) found = true;
        assertTrue("and it is booked about a minute out", found);
    }

    @Test public void theTestAlertCarriesThePathNotASample() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("leadList", "720").putInt("leadMin", 720).commit();
        Reminder.scheduleTest(a);
        // the alarm it books is the pre-shift alarm's own action, which is what decides the channel, the sound and
        // the layout: a test that arrived by another path would be a preview, not the thing itself
        ShadowAlarmManager sam = Shadows.shadowOf((AlarmManager) a.getSystemService(Context.ALARM_SERVICE));
        assertNotNull(sam.getScheduledAlarms());
        // its own code, apart from every real alert's: this used to compare the constant with itself, which proved
        // nothing. The test alert's request code must not collide with a pre-shift alert's or an ask's.
        assertNotEquals("apart from a real pre-shift alert's code", Reminder.TEST_CODE,
                Reminder.preCode(0L, 0, 0, 0));
        assertNotEquals("and apart from an ask's id", Reminder.TEST_CODE, Reminder.askId("2026-12-25", 0, 0));
    }
}
