package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Tapping the tab you are already on closes الإعدادات, and that tap is the whole way out: the next Back press has to
 * arm the exit. It popped the entry the board had pushed instead, closed a board that was already closed, and left
 * him pressing Back at a screen that would not move.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class GoTabBackTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("lang", "ar").commit();
        a.hidsC = null;
        a.render();
    }

    @Test public void theSameTabLeavesNothingForBackToEat() {
        a.openSettings();
        assertTrue("the board is open", a.settingsOpen);
        a.goTab(a.tab);
        assertFalse("the same tab closes it", a.settingsOpen);
        assertTrue("and leaves no step behind it", a.nav.depth() == 0);

        a.exitArmedAt = 0;
        a.handleBack();
        assertTrue("so the next Back press arms the exit instead of being eaten", a.exitArmedAt > 0);
    }
}
