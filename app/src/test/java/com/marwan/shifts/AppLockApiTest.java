package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The lock's asking, per Android version. On Android 9 the app lock could never be opened: the code asked with the
 * platform's BiometricPrompt from API 28 but called setDeviceCredentialAllowed, which arrived in API 29, so the
 * prompt threw NoSuchMethodError on 28 and the catch in ask() left the gate shut with nothing on the screen. These
 * hold both halves of the fix: 28 asks through the phone's own confirmation screen, and a prompt that cannot open
 * says so on the gate instead of waiting in silence.
 *
 * The two ways of asking are recorded rather than performed: Robolectric draws no fingerprint dialog, and its
 * KeyguardManager hands back no confirmation screen, so what is proved here is which way each version takes and
 * what the gate does when that way throws.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class AppLockApiTest {

    static MainActivity lockedApp() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putBoolean(AppLock.ON, true).commit();
        return a;
    }

    /** The lock with the phone able to answer, recording which way it asked, and able to throw on purpose. */
    static class TestLock extends AppLock {
        boolean usedKeyguard, usedPrompt, fail;
        TestLock(MainActivity a, boolean fail) { super(a); this.fail = fail; }
        @Override boolean canAuthenticate() { return true; }
        @Override void askWithKeyguard() {
            usedKeyguard = true;
            if (fail) throw new NoSuchMethodError("setDeviceCredentialAllowed");
        }
        @Override void askWithBiometricPrompt() {
            usedPrompt = true;
            if (fail) throw new NoSuchMethodError("setDeviceCredentialAllowed");
        }
    }

    static View gate(MainActivity a) {
        for (int i = 0; i < a.fl.getChildCount(); i++)
            if (AppLock.GATE.equals(a.fl.getChildAt(i).getTag())) return a.fl.getChildAt(i);
        return null;
    }

    /** True when the gate carries a visible line explaining that the phone would not ask. */
    static boolean saysItCannotAsk(View gate) {
        if (!(gate instanceof ViewGroup)) return false;
        ViewGroup g = (ViewGroup) gate;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c instanceof TextView && c.getVisibility() == View.VISIBLE
                    && ((TextView) c).getText().toString().equals(Loc.s(R.string.lock_cannot_ask))) return true;
            if (saysItCannotAsk(c)) return true;
        }
        return false;
    }

    @Test public void thePromptIsAskedOnlyFrom29Up() {
        for (int s : new int[]{21, 23, 26, 27, 28})
            assertFalse("API " + s + " must not ask with the platform prompt", AppLock.usesBiometricPrompt(s));
        for (int s : new int[]{29, 30, 31, 33, 34})
            assertTrue("API " + s + " asks with the platform prompt", AppLock.usesBiometricPrompt(s));
    }

    @Test public void onAndroid9TheGateAsksThroughThePhonesOwnScreen() {
        MainActivity a = lockedApp();
        TestLock lock = new TestLock(a, false);
        a.lock = lock;
        lock.show();
        assertNotNull("the gate must be over the app", gate(a));
        assertTrue("Android 9 asks through the phone's own confirmation screen", lock.usedKeyguard);
        assertFalse("and never through the prompt that would throw NoSuchMethodError there", lock.usedPrompt);
        assertFalse("it did ask, so the gate has nothing to complain about", saysItCannotAsk(gate(a)));
    }

    @Test public void aPromptThatCannotOpenSaysSoOnTheGate() {
        MainActivity a = lockedApp();
        TestLock lock = new TestLock(a, true);
        a.lock = lock;
        lock.show();
        assertNotNull("the gate stays up: no prompt, no unlock", gate(a));
        assertTrue("and the gate says why instead of waiting for a prompt that never comes",
                saysItCannotAsk(gate(a)));
    }

    /**
     * Android 9 and older unlock through the phone's own screen, which is a separate activity: the answer comes back
     * to onActivityResult, and onResume then asked for the lock again and put the gate straight back up. Unlocking
     * once must open the app, and the next real return to the app must ask again.
     */
    @Test public void unlockingOnceOnAndroid9OpensTheAppAndDoesNotAskAgain() {
        MainActivity a = lockedApp();
        TestLock lock = new TestLock(a, false);
        a.lock = lock;
        lock.show();
        assertNotNull("the gate is up before he unlocks", gate(a));

        // the phone's confirmation screen comes back OK, then the activity resumes, as it does on these versions
        lock.onCredentialResult(android.app.Activity.RESULT_OK);
        lock.show();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        assertNull("one unlock opens the app: the resume after it must not ask again", gate(a));

        // he leaves the app and comes back: that is a new visit, and it asks
        lock.onPause();
        lock.show();
        assertNotNull("a real return to the app is locked again", gate(a));
    }

    @Test public void aCancelledConfirmationLeavesTheGateUp() {
        MainActivity a = lockedApp();
        TestLock lock = new TestLock(a, false);
        a.lock = lock;
        lock.show();
        lock.onCredentialResult(android.app.Activity.RESULT_CANCELED);
        lock.show();
        assertNotNull("no unlock, no way past the gate", gate(a));
    }
}
