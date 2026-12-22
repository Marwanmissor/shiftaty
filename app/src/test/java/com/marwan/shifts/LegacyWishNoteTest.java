package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * The one-time migration into the roster database collected every key the roster owns, including a wish note, wrote
 * only the roster form, then deleted every key it had collected. A wish note was dropped without being migrated.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LegacyWishNoteTest {

    @Test public void aLegacyWishNoteIsMigratedAndNotDeleted() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.wipeForTest(c);
        Sync.OFF = true;
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().putString("n_r_2026-12-07_00", "عايز نايت").commit();
        RosterDb db = RosterDb.get(c);
        db.migrateForTest(c);
        assertEquals("the wish note reached the database", "عايز نايت", db.getNote("r", "2026-12-07", 0, 0));
        assertNull("and the old copy is gone", sp.getString("n_r_2026-12-07_00", null));
    }
}
