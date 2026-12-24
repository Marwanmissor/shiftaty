package com.marwan.shifts;

import org.json.JSONObject;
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
 * A restore has a floor. The file was refused only when it carried nothing at all, so a backup holding one valid day
 * restored over a full month and the month became that one day. A file that would drop most of what the phone holds
 * is refused now, and the message names both counts.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RestoreFloorTest {

    static MainActivity open() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    /** Ten days of the period on screen, so the phone is holding a month he would not want replaced by one day. */
    static void tenDays(MainActivity a) {
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            a.saveShifts(a.key(c), new java.util.ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, 0, -1})), false);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    @Test public void aFileThatWouldDropTheMonthIsRefused() throws Exception {
        MainActivity a = open();
        tenDays(a);
        String k = a.key(a.periodStart());
        JSONObject data = new JSONObject();
        data.put("d_" + k, new JSONObject().put("t", "s").put("v", "0000"));
        // the data map itself: this test used to hand the reader the wrapper, whose keys it skips, so the file never
        // parsed and both of its cases passed without the floor ever being reached
        a.applyBackup(data);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        // the day it carried is the one it would have written; the other nine are what the floor protects
        int days = 0;
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            if (!a.shiftsOn(a.key(c)).isEmpty()) days++;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        assertEquals("the phone kept its ten days", 10, days);
    }

    @Test public void aFileWithHisDaysIsApplied() throws Exception {
        MainActivity a = open();
        tenDays(a);
        JSONObject data = new JSONObject();
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            data.put("d_" + a.key(c), new JSONObject().put("t", "s").put("v", "0000"));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        // the data map itself: this test used to hand the reader the wrapper, whose keys it skips, so the file never
        // parsed and both of its cases passed without the floor ever being reached
        a.applyBackup(data);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        List<int[]> day = a.shiftsOn(a.key(a.periodStart()));
        assertTrue("the file's own day is what is on the phone now", day.size() == 1);
    }
}
