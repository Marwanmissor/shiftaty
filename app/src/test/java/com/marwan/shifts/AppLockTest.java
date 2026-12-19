package com.marwan.shifts;

import android.content.SharedPreferences;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The lock on the app: the gate covers the window, the row refuses to turn on where the phone cannot ask who he
 * is, and the app writes no secret of any kind. These replace the PIN pad's tests, and they fail on the build
 * before this one, where the lock was a PIN the app invented and hashed for itself.
 *
 * What no test here can show is the fingerprint dialog itself: the phone draws that, and a render of the app
 * cannot contain it. The gate, the guard and the absence of a stored secret are what can be proved off-device.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppLockTest {

    static SharedPreferences fresh() {
        SharedPreferences sp = RuntimeEnvironment.getApplication()
                .getSharedPreferences("lock-test", android.content.Context.MODE_PRIVATE);
        sp.edit().clear().commit();
        return sp;
    }

    /** The lock with the phone's answer under the test's control, since Robolectric enrols no fingerprint. */
    static AppLock lockThatCan(MainActivity a, boolean can) {
        return new AppLock(a) {
            @Override boolean canAuthenticate() { return can; }
        };
    }

    @Test public void theLockIsOffUntilHeTurnsItOn() {
        SharedPreferences sp = fresh();
        assertFalse("a fresh install is not locked", AppLock.enabled(sp));
        sp.edit().putBoolean(AppLock.ON, true).commit();
        assertTrue("on when he turned it on", AppLock.enabled(sp));
    }

    @Test public void aPhoneWithNothingToAskWithCannotBeLocked() {
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().commit();
        AppLock lock = lockThatCan(a, false);
        lock.toggle();
        assertFalse("the row must not turn the lock on", AppLock.enabled(a.sp));
        assertNull("and nothing must be over the window", gate(a));
    }

    @Test public void theGateCoversTheWholeWindowWhileLocked() {
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putBoolean(AppLock.ON, true).commit();
        AppLock lock = lockThatCan(a, true);
        a.lock = lock;
        lock.show();
        android.view.View gate = gate(a);
        assertNotNull("the gate must be over the app while it is locked", gate);
        assertEquals("covering the whole width, not a corner of it", -1, gate.getLayoutParams().width);
        assertEquals("and the whole height", -1, gate.getLayoutParams().height);
        assertTrue("and it must swallow taps meant for the app behind it", gate.isClickable());
        lock.hide();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        assertNull("unlocked takes it away", gate(a));
    }

    @Test public void aLockedAppWithNoPhoneAuthenticationLetsItselfOffInsteadOfShuttingHimOut() {
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putBoolean(AppLock.ON, true).commit();
        AppLock lock = lockThatCan(a, false);
        a.lock = lock;
        lock.show();
        assertFalse("no fingerprint and no screen lock: the lock turns itself off", AppLock.enabled(a.sp));
        assertNull("so the app is not hidden behind a gate nothing can open", gate(a));
    }

    @Test public void theAppWritesNoSecretAnywhere() {
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().commit();
        lockThatCan(a, true).toggle();
        assertTrue("the lock is on", AppLock.enabled(a.sp));
        // the one key the lock owns, and no value that looks like a PIN or a hash of one
        assertTrue("nothing but the on flag", a.sp.getAll().keySet().containsAll(java.util.Collections.singletonList(AppLock.ON)));
        for (java.util.Map.Entry<String, ?> e : a.sp.getAll().entrySet()) {
            String v = String.valueOf(e.getValue());
            assertFalse("a value that could be a stored PIN: " + e.getKey(), v.matches("\\d{4,6}"));
            assertFalse("a value shaped like a salt:hash: " + e.getKey(), v.matches("[0-9a-fA-F]{8,}:[0-9a-fA-F]{8,}.*"));
        }
        lockThatCan(a, true).toggle();
        assertFalse("off again", AppLock.enabled(a.sp));
    }

    /** The lock's gate in the activity's frame, found by the tag the lock puts on it. */
    static android.view.View gate(MainActivity a) {
        if (a.fl == null) return null;
        for (int i = 0; i < a.fl.getChildCount(); i++)
            if (AppLock.GATE.equals(a.fl.getChildAt(i).getTag())) return a.fl.getChildAt(i);
        return null;
    }
}
