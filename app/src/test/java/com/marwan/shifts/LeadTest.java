package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * One alert before a shift, at a lead he picks (his rule, 22 Dec). The hard part is the upgrade: the two switches of
 * the first builds must not move his alert by eleven hours when they are read into one setting.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeadTest {

    private SharedPreferences sp;

    @Before public void fresh() {
        Context c = RuntimeEnvironment.getApplication();
        sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().commit();
    }

    @Test public void theUpgradeKeepsTheAlertHeHad() {
        assertEquals("twelve hours stays twelve", 720, DataLayer.leadFromSwitches(true, false));
        assertEquals("both on keeps the earlier one he turned on", 720, DataLayer.leadFromSwitches(true, true));
        assertEquals("the default install keeps its hour", 60, DataLayer.leadFromSwitches(false, true));
        assertEquals("no alert stays no alert", -1, DataLayer.leadFromSwitches(false, false));
    }

    @Test public void readingTheOldSwitchesWritesTheNewSetting() {
        sp.edit().putBoolean("remindPre", true).putBoolean("remind1h", true).commit();
        assertEquals(720, Reminder.a_leadMin(sp));
        assertTrue("and it is written once", sp.contains("leadMin"));
        assertEquals(720, sp.getInt("leadMin", -1));
    }

    @Test public void aFreshInstallStartsAtTwelveHours() {
        // his number, 23 Dec: an install that has answered neither old switch gets twelve hours, not the app's old
        // guess of one
        assertEquals("nothing set at all is a fresh install", 720, Reminder.a_leadMin(sp));
    }

    @Test public void theLeadIsOnlyTheFireTimeNotTheAlarmsName() {
        // the same shift, three different leads: one alarm identity, so a change of lead moves the alarm
        assertEquals(Reminder.preCode(3, 1, 2, 0), Reminder.preCode(3, 1, 2, 0));
        assertNotEquals("two different shifts never share a code", Reminder.preCode(3, 1, 2, 0), Reminder.preCode(3, 2, 1, 0));
        // and the signature the re-booking compares carries the lead, so a new lead re-books instead of doing nothing
        java.util.Map<String, java.util.List<int[]>> map = new java.util.TreeMap<>();
        assertNotEquals(Reminder.alarmSig(new int[]{720}, map), Reminder.alarmSig(new int[]{60}, map));
    }

    @Test public void theBackupCarriesTheLeadAndItsOffValue() {
        assertTrue("the key is part of a backup", BackupKeys.allowed("leadMin"));
        assertEquals("no alert survives as no alert", -1, BackupKeys.clamp("leadMin", -1));
        assertEquals("a lead survives", 720, BackupKeys.clamp("leadMin", 720));
        assertEquals("and nothing longer than a day", 24 * 60, BackupKeys.clamp("leadMin", 5000));
    }

    @Test public void noAlertMeansNoAlarm() {
        sp.edit().putInt("leadMin", -1).commit();
        assertEquals("the receiver asks this before it speaks", -1, Reminder.a_leadMin(sp));
        assertFalse(DataLayer.leadFromSwitches(false, false) > 0);
    }
}
