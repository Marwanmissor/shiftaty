package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The lock's arithmetic, which is the part that can be got wrong silently: a PIN that is not the PIN, a stored
 * value that gives the PIN away, or a broken value that lets anyone in. These tests fail on the build before the
 * lock existed, and they fail again if any of those three happens.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppLockTest {

    static String stored(String pin) { return AppLock.store(pin, AppLock.newSalt(), 1000); }

    @Test public void aPinIsFourToSixDigitsAndNothingElse() {
        assertTrue(AppLock.validPin("1234"));
        assertTrue(AppLock.validPin("123456"));
        assertFalse("three digits is too short", AppLock.validPin("123"));
        assertFalse("seven is too long", AppLock.validPin("1234567"));
        assertFalse("letters are not a PIN", AppLock.validPin("12a4"));
        assertFalse("empty", AppLock.validPin(""));
        assertFalse("null", AppLock.validPin(null));
        assertFalse("spaces are not digits", AppLock.validPin("12 4"));
    }

    @Test public void theRightPinOpensItAndTheWrongOneDoesNot() {
        String s = stored("4821");
        assertTrue("the PIN it was made from", AppLock.verify(s, "4821"));
        assertFalse("another PIN of the same length", AppLock.verify(s, "4822"));
        assertFalse("a longer PIN that starts with it", AppLock.verify(s, "48210"));
        assertFalse("empty", AppLock.verify(s, ""));
    }

    @Test public void theStoredValueDoesNotContainThePin() {
        String s = stored("4821");
        assertFalse("the PIN is not in the stored value", s.contains("4821"));
        assertEquals("and it is the three parts the verifier reads", 3, s.split(":").length);
    }

    @Test public void theSamePinOnTwoPhonesIsStoredDifferently() {
        String a = stored("1111"), b = stored("1111");
        assertNotEquals("each lock gets its own salt", a, b);
        assertTrue(AppLock.verify(a, "1111"));
        assertTrue(AppLock.verify(b, "1111"));
    }

    @Test public void aBrokenStoredValueLetsNobodyIn() {
        assertFalse("null", AppLock.verify(null, "1234"));
        assertFalse("empty", AppLock.verify("", "1234"));
        assertFalse("no colons", AppLock.verify("garbage", "1234"));
        assertFalse("bad iteration count", AppLock.verify("0:00ff:00ff", "1234"));
        assertFalse("odd hex", AppLock.verify("1000:abc:def", "1234"));
        assertFalse("not hex at all", AppLock.verify("1000:zz:zz", "1234"));
        assertFalse("empty hash", AppLock.verify("1000:00ff:", "1234"));
        assertFalse("null PIN", AppLock.verify(stored("1234"), null));
    }

    @Test public void theLockIsOffUntilItIsTurnedOnWithAPin() {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication()
                .getSharedPreferences("lock-test", android.content.Context.MODE_PRIVATE);
        sp.edit().clear().commit();
        assertFalse("nothing set yet", AppLock.enabled(sp));
        sp.edit().putBoolean(AppLock.ON, true).commit();
        assertFalse("on without a PIN is not a lock", AppLock.enabled(sp));
        sp.edit().putString(AppLock.PIN, stored("1234")).commit();
        assertTrue("on with a PIN", AppLock.enabled(sp));
    }
}
