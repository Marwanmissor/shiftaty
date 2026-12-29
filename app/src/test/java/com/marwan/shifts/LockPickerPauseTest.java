package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.WindowManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A file chooser or a photo grid is the system's window over the app, not a visit ending.
 *
 * The gate came back behind the chooser: he opened a backup file with the lock on and found himself asked for his
 * fingerprint on the way back, mid-restore. The pause the picker causes is suppressed, and a real pause still ends
 * the visit.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LockPickerPauseTest {

    @Test public void aPickerDoesNotEndTheVisitButLeavingDoes() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().putBoolean(AppLock.ON, true).commit();

        // a real pause ends the visit: the roster goes back behind the screenshot flag
        a.lock.onPause();
        assertTrue("leaving puts the flag back on",
                (a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0);

        a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        // the picker's pause is not leaving
        a.lock.suppressNextPause = true;
        a.lock.onPause();
        assertEquals("a chooser is not a visit ending",
                0, a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE);

        // and the suppression is spent: the next pause is a real one again
        a.lock.onPause();
        assertTrue("the pause after the picker ends the visit",
                (a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0);
    }
}
