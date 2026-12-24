package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * An answer from the notification is not overwritten by the open screen (reviewer H8).
 *
 * The tap wrote the database and left the screen's memory alone, so the next edit of that day saved the old state
 * back over the answer: he answered «في الميعاد» from the notification and the mark was gone by the next tap in the
 * app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NotificationAnswerTest {

    static MainActivity app() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        return a;
    }

    @Test public void theScreensCopyOfTheDayIsDroppedAfterTheNotificationWrites() {
        MainActivity a = app();
        String key = a.key(a.today());
        a.saveShifts(key, new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
        // the screen reads the day, and keeps what it read
        List<int[]> before = a.shiftsOn(key);
        assertEquals("nothing marked yet", 0, before.get(0).length > 2 ? before.get(0)[2] : 0);
        // the answer arrives from the notification, in the same process
        Reminder.writeStatus(RuntimeEnvironment.getApplication(), key, 0, 0, ShiftStore.ST_ABSENT);
        // and the screen's next read is the database, not its old copy
        List<int[]> after = a.shiftsOn(key);
        assertEquals("the screen sees the answer it did not make", ShiftStore.ST_ABSENT, after.get(0)[2]);
        assertTrue("and the row keeps the answered flag",
                ShiftStore.answered(after.get(0)));
    }
}
