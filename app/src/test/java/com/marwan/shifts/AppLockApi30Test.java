package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The other half of the split: from Android 10 up the lock asks with the platform prompt, not the old screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class AppLockApi30Test {

    @Test public void onAndroid10AndUpTheGateAsksWithThePrompt() {
        MainActivity a = AppLockApiTest.lockedApp();
        AppLockApiTest.TestLock lock = new AppLockApiTest.TestLock(a, false);
        a.lock = lock;
        lock.show();
        assertTrue("Android 10 asks with the platform prompt", lock.usedPrompt);
        assertFalse("and not through the older confirmation screen", lock.usedKeyguard);
    }
}
