package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

/**
 * A day opened from a widget waits for the lock (reviewer M2).
 *
 * The day sheet is a dialog, which is a window of its own and sits above the lock's cover: opened from a widget while
 * the lock was up, the roster was readable above the gate.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetDayLockTest {

    static MainActivity app(boolean lockOn) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putBoolean(AppLock.ON, lockOn).commit();
        a.hidsC = null;
        return a;
    }

    static Intent dayIntent(MainActivity a) {
        Intent i = new Intent();
        i.putExtra("day", a.key(a.today()));
        return i;
    }

    /** The day sheet is a fragment, so that is what "open" means here. */
    static boolean sheetOpen(MainActivity a) {
        ShadowLooper.idleMainLooper();
        return a.getFragmentManager().findFragmentByTag(SheetFragment.TAG) != null;
    }

    @Test public void withTheLockOffTheDayOpensAtOnce() {
        MainActivity a = app(false);
        a.openDayFromIntent(dayIntent(a));
        assertTrue("the sheet is on screen", sheetOpen(a));
    }

    @Test public void withTheLockOnItWaitsForTheUnlock() {
        MainActivity a = app(true);
        a.openDayFromIntent(dayIntent(a));
        assertFalse("nothing is drawn above the gate", sheetOpen(a));
        // and the queued day is opened by the gate lifting, not dropped
        a.lock.show();   // the gate goes up
        ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
        a.lock.hide();   // the unlock: what waited for the gate runs now
        ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
        assertTrue("the day opens once the gate is out of the way", sheetOpen(a));
    }
}
