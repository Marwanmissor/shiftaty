package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.WindowManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The roster goes back behind the secure flag when the app leaves the screen (reviewer M1).
 *
 * The lock clears FLAG_SECURE when it lifts, so a screenshot is possible while he is in the app. Nothing put it back,
 * so a phone with the lock on showed the roster in the recents thumbnail after unlocking.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LockRecentsTest {

    static final int SECURE = WindowManager.LayoutParams.FLAG_SECURE;

    static MainActivity app(boolean lockOn) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putBoolean(AppLock.ON, lockOn).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void leavingTheAppHidesItAgain() {
        MainActivity a = app(true);
        a.getWindow().clearFlags(SECURE);      // where the lock leaves it after unlocking
        a.lock.onPause();
        assertTrue("the flag is back on the way out",
                (a.getWindow().getAttributes().flags & SECURE) != 0);
    }

    @Test public void withoutTheLockNothingChanges() {
        MainActivity a = app(false);
        a.getWindow().clearFlags(SECURE);
        a.lock.onPause();
        assertFalse("no lock, no flag: screenshots keep working",
                (a.getWindow().getAttributes().flags & SECURE) != 0);
    }
}
