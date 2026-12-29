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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * The shift question's alarms are cancelled when they stop being wanted.
 *
 * Turning the question off left the alarms that were already booked in place, so a phone kept asking about shifts
 * for days after he switched the question off. The alarms now carry their codes, and a pass cancels the ones it did
 * not book.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AskStaleCancelTest {

    @Test public void turningTheQuestionOffCancelsTheAlarmsItBooked() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = Reminder.sp(c);
        sp.edit().clear().putBoolean("askShift", true).putString("hids", "0").putString("h0", "مستشفى أ")
                .putInt("htu_0", 12).commit();
        // a day shift two days ahead, so its question is still in the future
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_MONTH, 2);
        RosterDb.get(c).putRaw("d_" + MainActivity.key(t),
                ShiftStore.encode(new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1}))));

        Reminder.scheduleAsk(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        assertTrue("the question is booked while it is on", Shadows.shadowOf(am).getScheduledAlarms().size() > 0);

        sp.edit().putBoolean("askShift", false).commit();
        Reminder.scheduleAsk(c);
        assertEquals("and cancelled when he turns it off: " + Shadows.shadowOf(am).getScheduledAlarms().size(),
                0, Shadows.shadowOf(am).getScheduledAlarms().size());
    }
}
