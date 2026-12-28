package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The theme migration never overwrites a choice that is already stored. The marker that says "already migrated" can be
 * lost while the family and mode it guards are still there - an export or a restore removes keys it did not write - and
 * re-running the migration then read the old `theme` value back over his choice and landed the mode on DAY.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemeMigrateGuardTest {

    android.content.SharedPreferences sp;

    @Before public void fresh() {
        RosterDb.reset();
        sp = RuntimeEnvironment.getApplication().getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE);
        sp.edit().clear().commit();
    }

    @Test public void aStoredChoiceIsNeverRewrittenByTheMigration() {
        // his choice, already in the model, with the legacy key and the marker both gone
        sp.edit().putInt("themeFam", 2).putInt("themeMode", Selection.NIGHT).putInt("theme", 1).commit();
        Selection s = Selection.read(sp);
        assertEquals("the family he chose is kept", 2, s.family);
        assertEquals("and the side he chose is kept", Selection.NIGHT, s.mode);
        assertEquals("and the marker is put back so this cannot run again", true, sp.getBoolean("themeSel", false));
    }
}
