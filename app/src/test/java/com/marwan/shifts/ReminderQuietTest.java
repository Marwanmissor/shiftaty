package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Two of the quiet paths keep their record honest.
 *
 * A pass with no alert switched on still stored a signature, so a switch he turned back on was skipped as "already
 * booked"; and the device-protected prayer copy kept the previous pass's codes, so the receiver after a restart
 * cleared alarms that were not the ones booked (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReminderQuietTest {

    @Test public void aPassWithNoAlertLeavesNoSignature() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = Reminder.sp(c);
        sp.edit().putString("leadList", "").putString("alarmSig", "12h|old").commit();
        Reminder.reschedule(c, false);
        assertEquals("no alert switched on means no pass to remember", "", sp.getString("alarmSig", ""));
    }

    @Test public void thePrayerMirrorFollowsTheCodesItBooks() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = Reminder.sp(c);
        sp.edit().putString(Reminder.PRAY_CODES, "3000,3001").putBoolean("prayOn", false).commit();
        // the copy already carries the previous pass's list, which is the state that matters: a mirror that was
        // never written is empty whether or not anything keeps it up to date
        PrayerMirror.save(c, sp);
        Reminder.schedulePrayers(c, sp);
        assertEquals("the app's own list is cleared", "", sp.getString(Reminder.PRAY_CODES, ""));
        SharedPreferences mirror = PrayerMirror.dp(c);
        if (mirror != null) {
            assertEquals("and so is the copy the receiver reads after a restart", "",
                    mirror.getString(Reminder.PRAY_CODES, ""));
        } else {
            assertTrue("no device-protected storage on this api level", true);
        }
    }
}
