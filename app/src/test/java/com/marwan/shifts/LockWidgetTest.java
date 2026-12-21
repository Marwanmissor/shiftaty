package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.WindowManager;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Reviewer item 3: the lock covers the picture of the screen as well as the screen, and the widget follows the
 * lock instead of printing the roster beside a locked app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LockWidgetTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void aLockedWindowRefusesToBePhotographed() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putBoolean(AppLock.ON, true).commit();
        int before = a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE;
        assertEquals("a fresh window is not secure", 0, before);
        AppLockTest.lockThatCan(a, true).show();
        int after = a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE;
        assertTrue("the lock sets FLAG_SECURE while it is up", after != 0);
    }

    @Test public void theWidgetSaysLockedInsteadOfTheRoster() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        MainActivity a = WidgetShotTest.seeded("ar");
        String open = row0(a);
        a.sp.edit().putBoolean(AppLock.ON, true).commit();
        String locked = row0(a);
        assertEquals("the locked row is the lock's own line", Loc.s(R.string.widget_locked), locked);
        assertNotEquals("and it is not the shift the open widget shows", open, locked);
    }

    /** The row as it reaches the launcher: the RemoteViews applied to a host, read back as text. */
    static String row0(Context a) {
        android.widget.RemoteViews rv = ShiftWidget.render(a, ShiftWidget.load(a), R.layout.widget);
        android.widget.FrameLayout host = new android.widget.FrameLayout(a);
        android.view.View v = rv.apply(a, host);
        android.widget.TextView t = v.findViewById(R.id.w_info0);
        return t == null ? null : t.getText().toString();
    }
}
