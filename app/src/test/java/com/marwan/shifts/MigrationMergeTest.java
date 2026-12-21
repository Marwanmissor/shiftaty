package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Map;

/**
 * Muse's finding A, the one that could lock him out: a day that names the same shift twice with different marks
 * ("0001,0002") is stored as one row with both marks ("0003"), and the migration's check compared the old raw string
 * with the read-back. It threw "migration mismatch", the app showed the failure box, and every launch failed the
 * same way because the old preferences were never deleted.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MigrationMergeTest {

    @Test public void aDayThatNamesOneShiftTwiceDoesNotBlockTheMigration() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        c.deleteDatabase("roster.db");
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear()
                .putString("d_2026-12-05", "0001,0002")
                .putString("d_2026-12-06", "0016,10")
                .putString("hids", "0")
                .putString("h0", "صيدناوي")
                .commit();
        RosterDb db = RosterDb.get(c);
        assertNull("the migration did not fail", RosterDb.migrationError);
        assertEquals("the two marks are one shift with both", "0003", db.getDay("d_", "2026-12-05"));
        Map<String, String> all = db.exportAll();
        assertEquals("and a day of two different shifts is untouched", "0016,10", all.get("d_2026-12-06"));
    }
}
