package com.marwan.shifts;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The exact-alarm permission: the app has to ask for it, and it has to book its alarms again when the answer
 * changes. Before this it only declared and checked it, so on a fresh Android 12+ install every reminder was
 * booked inexactly for good.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class ExactAlarmTest {

    /**
     * Nothing the receiver started may outlive the test that started it: the work is on its own thread, and a write
     * that lands after this class's own wipe is a row the next class reads and did not put there.
     */
    @org.junit.After public void drainTheReceiver() { Reminder.awaitLast(); }


    @Test public void theRequestGoesToTheSystemForOurOwnPackage() {
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(a).getNextStartedActivity();
        boolean asked = Awake.askExact(a);
        assertTrue("the request is made on this API level", asked);
        Intent in = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(in);
        assertEquals(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, in.getAction());
        assertNotNull("the request names our package", in.getData());
        assertEquals("package:" + a.getPackageName(), in.getData().toString());
    }

    @Test public void aChangeOfAnswerBooksEverythingAgain() {
        Sync.OFF = true;
        Context c = org.robolectric.RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().commit();
        // first look only remembers the answer; there is nothing booked yet to re-book
        assertFalse(Reminder.rebookIfExactChanged(c, sp));
        assertTrue(sp.contains("exactWas"));
        // the same answer again does nothing
        assertFalse(Reminder.rebookIfExactChanged(c, sp));
        // the phone changed its mind
        sp.edit().putBoolean("exactWas", !sp.getBoolean("exactWas", false)).commit();
        assertTrue(Reminder.rebookIfExactChanged(c, sp));
        assertFalse("and it settles again", Reminder.rebookIfExactChanged(c, sp));
    }

    /**
     * The re-book actually books. The old test flipped the stored answer by hand and asserted the booleans only,
     * so a refreshAll that booked nothing at all still passed. This one looks at the alarms the phone now holds:
     * after the answer changes there are alarms of ours booked again, and they are the wake-the-phone kind.
     */
    @Test public void aChangeOfAnswerBooksTheAlarmsAgain() {
        Sync.OFF = true;
        Context c = org.robolectric.RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().commit();
        assertFalse(Reminder.rebookIfExactChanged(c, sp));      // first look only remembers
        android.app.AlarmManager am = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        org.robolectric.shadows.ShadowAlarmManager sam = Shadows.shadowOf(am);
        // the phone changed its mind, and the pass that follows has to put alarms back on the system
        sp.edit().putBoolean("exactWas", !sp.getBoolean("exactWas", false)).commit();
        assertTrue(Reminder.rebookIfExactChanged(c, sp));
        int ours = 0;
        for (org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm s : sam.getScheduledAlarms()) {
            if (s.operation == null) continue;
            android.content.Intent in = Shadows.shadowOf(s.operation).getSavedIntent();
            if (in == null || in.getAction() == null) continue;
            if (in.getAction().startsWith("com.marwan.shifts.")) {
                ours++;
                assertTrue("an alarm of ours wakes the phone", s.allowWhileIdle);
            }
        }
        assertTrue("the re-book booked alarms, it did not just say it did", ours > 0);
    }

    /**
     * The receiver path: Android 13 tells the app the moment the answer changes, and that broadcast has to leave
     * the stored answer up to date, or the next time he opens the app it re-books the whole set for nothing.
     */
    @Test public void theReceiverRemembersTheNewAnswer() throws Exception {
        Sync.OFF = true;
        Context c = org.robolectric.RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().commit();
        Reminder.rebookIfExactChanged(c, sp);                    // remembers the current answer
        sp.edit().putBoolean("exactWas", !Reminder.exactOk(c)).commit();
        new Reminder().onReceive(c, new android.content.Intent(
                android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED));
        for (int i = 0; i < 100 && sp.getBoolean("exactWas", false) != Reminder.exactOk(c); i++) Thread.sleep(50);
        assertEquals("the receiver stored the answer the phone just gave",
                Reminder.exactOk(c), sp.getBoolean("exactWas", false));
    }
}
