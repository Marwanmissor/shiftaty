package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * A day asked for while he is already inside the app opens now, not at the next unlock.
 *
 * openDayFromIntent asked AppLock.up(this), which reads the preference that says the lock is turned on, and deferred
 * the day even when the lock was already lifted: with the lock on, a widget row or the insights discount row did
 * nothing, and the sheet jumped up the next time he unlocked (Gemini on 03c92bb, 26 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DayOpensWhileUnlockedTest {

    /**
     * And a day that arrives before the activity is in front waits: a widget tap comes through onNewIntent before
     * onResume, and opening the sheet there put it up only for the lock's own dismissAll to close it.
     */
    @Test public void aDayThatArrivesBeforeTheActivityIsInFrontWaits() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().putBoolean(AppLock.ON, true).commit();
        a.resumed = false;                  // the state of a tap that lands before onResume

        int before = 0;
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d != null && d.isShowing()) before++;
        Intent i = new Intent();
        i.putExtra("day", MainActivity.key(a.today()));
        a.openDayFromIntent(i);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        int after = 0;
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d != null && d.isShowing()) after++;
        assertEquals("nothing opens until the activity is in front", before, after);
    }

    @Test public void aDayOpensWithTheLockOnAndTheCoverDown() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        // the visit he is in, with the lock on and already unlocked: the gate went up and came down
        a.sp.edit().putBoolean(AppLock.ON, true).commit();
        a.lock.show();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        a.lock.hide();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("the cover is down", a.lock == null || !a.lock.showing());

        int before = 0;
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d != null && d.isShowing()) before++;

        Intent i = new Intent();
        i.putExtra("day", MainActivity.key(a.today()));
        a.openDayFromIntent(i);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        int after = 0;
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d != null && d.isShowing()) after++;
        assertEquals("the day's sheet opens now, not at the next unlock", before + 1, after);
    }
}
