package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The one writer that is not a tap: the migration, which runs on every read of the selection.
 *
 * If the marker that says "this was migrated" goes missing while the family and mode are still stored, a migration that
 * ran again would read the old `theme` key and write its side over the live choice: a flash to light and a return to
 * dark on the next read, with the picker's segment moving. That is the shape of what he recorded, so the guard is
 * pinned here: with the keys stored, a read writes nothing of the old model and only puts the marker back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemeMigrateNoWriteTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void aLostMarkerDoesNotRewriteALiveChoice() {
        // he is on a night side, and the legacy key still holds a light look from an old install: that is the value
        // a re-run migration would write over his choice, and it is what a flash to light would be made of
        a.sp.edit().clear()
                .putInt("themeFam", 0).putInt("themeMode", Selection.NIGHT)
                .putBoolean("themeFam6", true)
                .putInt("theme", UiKit.FAMILIES[0].day)
                .commit();

        Selection s = Selection.of(a);

        assertEquals("the mode he chose is still the mode", Selection.NIGHT, s.mode);
        assertEquals("and the stored mode was not written over", Selection.NIGHT, a.sp.getInt("themeMode", -1));
        assertTrue("and the marker is back, so the migration does not run again", a.sp.getBoolean("themeSel", false));
    }
}
