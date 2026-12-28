package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

/**
 * The alarm icon is a door into the app. setAlarmClock draws it in the status bar and on the lock screen, and what a
 * tap does is the show intent's business: built as a broadcast, as it was, the tap went to a receiver that does not
 * exist and the app never opened.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmIconOpensAppTest {

    @Test public void theAlarmIconOpensTheApp() {
        Context c = RuntimeEnvironment.getApplication();
        Sync.OFF = true;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        // the exact-alarm grant is what puts the booking on setAlarmClock, which is the call that draws the icon
        Shadows.shadowOf(am).setCanScheduleExactAlarms(true);
        PendingIntent fire = PendingIntent.getBroadcast(c, 1, new android.content.Intent(c, Reminder.class),
                PendingIntent.FLAG_IMMUTABLE);
        Reminder.setAt(c, System.currentTimeMillis() + 600000L, fire);

        ShadowAlarmManager.ScheduledAlarm a = Shadows.shadowOf(am).peekNextScheduledAlarm();
        assertTrue("an alarm was booked", a != null);
        assertTrue("and it carries the icon's own intent", a.showIntent != null);
        assertTrue("which opens the app rather than broadcasting to nothing",
                Shadows.shadowOf(a.showIntent).isActivityIntent());
    }
}
