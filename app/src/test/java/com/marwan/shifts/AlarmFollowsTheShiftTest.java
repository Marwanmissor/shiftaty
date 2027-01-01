package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.content.Context;
import android.widget.EditText;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The alert is booked from the shift's own hour, so moving that hour has to move the alert. He changed a day shift
 * from eight to seven and the alarm went on ringing for eight until the next time a shift was saved: the settings
 * page wrote the new hour and nothing booked it again.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmFollowsTheShiftTest {
    @After public void realClock() { TestClock.real(); }

    static Context ctx() { return RuntimeEnvironment.getApplication(); }

    static Set<Integer> bookedCodes() {
        Set<Integer> out = new HashSet<>();
        AlarmManager am = (AlarmManager) ctx().getSystemService(Context.ALARM_SERVICE);
        for (ShadowAlarmManager.ScheduledAlarm s : Shadows.shadowOf(am).getScheduledAlarms()) {
            if (s.operation != null) out.add(Shadows.shadowOf(s.operation).getRequestCode());
        }
        return out;
    }

    static long at(MainActivity a, Calendar day, int hour) {
        Calendar c = (Calendar) day.clone();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Any of the lead positions booked for a shift starting at this instant. */
    static boolean bookedFor(long start) {
        Set<Integer> booked = bookedCodes();
        for (int pos = 0; pos < DataLayer.MAX_LEADS; pos++)
            if (booked.contains(Reminder.preCode(start, 0, 0, pos))) return true;
        return false;
    }

    private MainActivity open(Calendar shiftDay) {
        RosterDb.wipeForTest(ctx());
        // the real clock on purpose: the booking pass walks its nine days from the wall clock, not from the held one
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(a.getApplication()).grantPermissions("android.permission.POST_NOTIFICATIONS");
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12)
                .putBoolean("remind", true).putBoolean("askShift", true).commit();
        a.hidsC = null;
        MainActivity.applyTimes(a.sp);
        if (a.settings == null) a.settings = new SettingsScreen(a);
        String k = a.key(shiftDay);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        TestWait.settle();   // the day has to be in the database before anything books from it
        return a;
    }

    @Test public void movingTheShiftMovesItsAlarm() {
        Calendar day = Calendar.getInstance();
        day.add(Calendar.DAY_OF_MONTH, 1);   // tomorrow's shift: at least one of its leads is still ahead
        MainActivity a = open(day);
        AlarmManager am = (AlarmManager) ctx().getSystemService(Context.ALARM_SERVICE);
        Shadows.shadowOf(am).setCanScheduleExactAlarms(true);
        Reminder.rescheduleAll(ctx());
        TestWait.settle();
        assertTrue("the alert for an eight o'clock shift is booked", bookedFor(at(a, day, 8)));

        EditText box = new EditText(a);
        box.setText("7");
        a.settings.saveHour(box, 0, true);
        TestWait.settle();

        assertTrue("the alert now stands at the seven o'clock he saved", bookedFor(at(a, day, 7)));
        assertFalse("and the eight o'clock one is gone, not left ringing beside it", bookedFor(at(a, day, 8)));
    }
}
