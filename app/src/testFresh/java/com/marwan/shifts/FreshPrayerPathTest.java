package com.marwan.shifts;

import static org.junit.Assert.assertFalse;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The fresh edition owes no release check, and books none.
 *
 * Sync.run's offline branch asked the release question for both editions, so a build that never updates itself
 * recorded a debt it could never pay and scheduled the job that pays it (Gemini, 90). The guard is
 * Update.selfUpdates(), which is only false in this edition, so this test lives in the fresh variant: it is the only
 * place that branch can be reached.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class FreshPrayerPathTest {

    @Test public void theFreshEditionBooksNoReleaseDebt() throws Exception {
        assertFalse("this test only means anything in the fresh edition", Update.selfUpdates());
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = Sync.sp(c);
        sp.edit().putBoolean(Sync.A_SKIP, false).commit();
        Sync.OFF = false;   // take the real offline branch, not the tests' network switch
        Thread t = new Thread(() -> Sync.run(c), "fresh-run");
        t.start();
        t.join(10000);
        assertFalse("a build that does not update itself owes no check", sp.getBoolean(Sync.A_SKIP, false));
        Sync.OFF = true;
    }
}
