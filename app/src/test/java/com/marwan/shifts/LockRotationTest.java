package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/**
 * Rotating the phone does not ask for the password again (his report, 24 December).
 *
 * A rotation recreates the activity, and the lock decided from that activity's own lifecycle, so it could not tell a
 * recreation from a return to the app: with auto-rotate on, every rotation asked again and the app was unusable.
 * Leaving the app still locks, which is the whole point of the lock.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LockRotationTest {

    private static final int SECURE = WindowManager.LayoutParams.FLAG_SECURE;

    private static ActivityController<MainActivity> build(boolean lockOn) {
        RosterDb.reset();
        Sync.OFF = true;
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class);
        c.setup();
        MainActivity a = c.get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putBoolean(AppLock.ON, lockOn).commit();
        a.hidsC = null;
        return c;
    }

    /** The gate, found by the tag the cover carries. */
    static View gate(MainActivity a) {
        return a.getWindow().getDecorView().findViewWithTag(AppLock.GATE);
    }

    @Test public void aRotationWhileUnlockedDoesNotAskAgain() {
        ActivityController<MainActivity> c = build(true);
        MainActivity a = c.get();
        a.lock.hide();                          // he has unlocked for this visit
        assertNull("the gate is gone once he is in", gate(a));
        // the phone turns: the activity is destroyed and rebuilt for the new orientation
        c.configurationChange(org.robolectric.RuntimeEnvironment.getApplication().getResources().getConfiguration());
        MainActivity after = c.get();
        assertNotNull("the activity was rebuilt", after);
        assertNull("and the gate did not come back for a rotation", gate(after));
    }

    @Test public void aRotationWhileUnlockedLeavesTheScreenRecordable() {
        ActivityController<MainActivity> c = build(true);
        MainActivity a = c.get();
        a.lock.hide();
        // the pause a rotation runs puts the flag on for the thumbnail; the rebuilt activity skips the gate, so the
        // flag has to come off there or every screenshot inside the app is «protected content» until he leaves
        c.configurationChange(org.robolectric.RuntimeEnvironment.getApplication().getResources().getConfiguration());
        MainActivity after = c.get();
        assertNull("no gate for the rebuilt activity", gate(after));
        assertFalse("and the screen can be captured again",
                (after.getWindow().getAttributes().flags & SECURE) != 0);
    }

    @Test public void leavingTheAppLocksAgain() {
        ActivityController<MainActivity> c = build(true);
        MainActivity a = c.get();
        a.lock.hide();
        // home, or another app: the activity pauses and stops with no configuration change behind it
        c.pause().stop();
        c.start().resume();
        a.lock.show();
        assertNotNull("so the gate is back when he returns", gate(a));
    }

}
