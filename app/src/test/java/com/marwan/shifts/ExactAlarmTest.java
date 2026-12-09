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
}
