package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The hospital chooser is a dialog, and a dialog is its own window: it cannot sit under the lock, which is a view
 * inside the activity. It used to be opened on the line after the lock was shown, so it came up on top of the gate.
 * It now waits for the gate to lift.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ChooserUnderLockTest {

    @Test public void workForAfterTheGateWaitsForIt() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Dlg.dismissAll();
        a.sp.edit().putBoolean(AppLock.ON, true).commit();
        boolean[] ran = {false};
        AppLock lock = AppLockTest.lockThatCan(a, true);
        lock.afterUnlock(() -> ran[0] = true);
        lock.show();
        assertFalse("nothing asks him anything while the gate is up", ran[0]);
        lock.hide();
        assertTrue("and it is asked the moment the gate lifts", ran[0]);
    }

    @Test public void withNoGateItIsAskedStraightAway() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Dlg.dismissAll();
        a.sp.edit().remove(AppLock.ON).commit();
        boolean[] ran = {false};
        AppLock lock = AppLockTest.lockThatCan(a, true);
        lock.afterUnlock(() -> ran[0] = true);
        lock.show();
        assertTrue("a lock that is off asks nothing of him, so the work runs", ran[0]);
    }
}
