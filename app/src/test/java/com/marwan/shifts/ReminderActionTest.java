package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * The evening reminder belongs to its own action.
 *
 * The block at the end of onReceive() - tomorrow's shifts, then booking tomorrow's alarm - ran for any action that
 * reached it, so an action that is not ours, or one of our own that fell through, posted a reminder about a day he
 * never asked to be reminded about.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReminderActionTest {

    /**
     * Nothing the receiver started may outlive the test that started it: the work is on its own thread, and a write
     * that lands after this class's own wipe is a row the next class reads and did not put there.
     */
    @org.junit.After public void drainTheReceiver() { Reminder.awaitLast(); }


    @Test public void anActionThatIsNotTheEveningReminderSaysNothing() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = Reminder.sp(c);
        sp.edit().clear().putBoolean("remind", true).putString("hids", "0").putString("h0", "مستشفى أ")
                .putInt("htu_0", 12).commit();
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_MONTH, 1);
        RosterDb.get(c).putRaw("d_" + MainActivity.key(t),
                ShiftStore.encode(new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1}))));

        new Reminder().onReceive(c, new Intent("com.marwan.shifts.SOMETHING_ELSE"));

        // the evening block also books tomorrow's alarm: a foreign action must not book one
        android.app.AlarmManager am = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        assertEquals("a foreign action books nothing: " + Shadows.shadowOf(am).getScheduledAlarms().size(),
                0, Shadows.shadowOf(am).getScheduledAlarms().size());
    }
}
