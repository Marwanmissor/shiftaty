package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The four ways a restore or an upgrade could have cost him real data. Each test here failed on 4a7b4e0 and passes
 * after the fix: a junk file that emptied the roster and still said «تم», a note that came back on the wrong kind,
 * a repeated shift that blocked startup, and two notes on one kind that blocked it the same way.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class DataSafetyFixTest {

    static void idle() { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2)); }

    /** Runs the one-time migration again, as it would on a first start: the marker row is what stops it. */
    static void migrateAgain(MainActivity a) {
        a.db().getWritableDatabase().delete("meta", "k=?", new String[]{"migrated_v1"});
        a.db().migrateForTest(a);
    }

    /** A file the reader can open but cannot use must leave the roster exactly as it was. */
    @Test public void aJunkFileDoesNotReplaceAGoodRoster() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        a.db().putDay("d", "2026-12-03", "10");
        Map<String, String> before = a.db().exportAll();
        assertFalse("the roster starts with a day in it", before.isEmpty());
        JSONObject d = new JSONObject();
        // every entry is the wrong type for its key, so the reader keeps none of them
        d.put("h0", new JSONObject().put("t", "i").put("v", 5));
        d.put("d_2026-12-03", new JSONObject().put("t", "i").put("v", 5));
        a.applyBackup(d);
        idle();
        assertEquals("the roster survived a file with nothing usable in it", before, a.db().exportAll());
    }

    /** A file that carries settings and no roster at all leaves the roster alone and still restores the settings. */
    @Test public void aSettingsOnlyFileLeavesTheRosterAlone() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        a.db().putDay("d", "2026-12-03", "10");
        Map<String, String> before = a.db().exportAll();
        JSONObject d = new JSONObject();
        d.put("travelgap", new JSONObject().put("t", "i").put("v", 21));
        a.applyBackup(d);
        idle();
        assertEquals(before, a.db().exportAll());
        SharedPreferences sp = a.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        assertEquals(21, sp.getInt("travelgap", 0));
    }

    /** A note keyed on a retired kind comes back on the kind the shift is actually stored under. */
    @Test public void aNoteComesBackOnItsShiftKind() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        Map<String, String> m = new LinkedHashMap<>();
        m.put("d_2026-12-03", "10");          // kind 1, hospital 0
        m.put("n_2026-12-03_70", "call lab"); // kind 7 is the retired spelling of kind 1
        a.db().replaceAll(m);
        assertEquals("call lab", a.db().getNote("2026-12-03", 1, 0));
    }

    /** Two identical shifts in one day string are folded by the writer, so the check must fold them too. */
    @Test public void aRepeatedShiftDoesNotBlockStartup() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        SharedPreferences sp = a.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().putString("d_2026-12-03", "10,10").commit();
        migrateAgain(a);
        assertEquals("10", a.db().getDay("d", "2026-12-03"));
        assertNull("the old key is gone once the check passed", sp.getString("d_2026-12-03", null));
    }

    /** Two notes that normalise onto one kind must not fail the check and lock the app out of its own data. */
    @Test public void twoNotesOnOneKindDoNotBlockStartup() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        SharedPreferences sp = a.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().putString("d_2026-12-04", "10")
                 .putString("n_2026-12-04_10", "night")
                 .putString("n_2026-12-04_70", "c note")
                 .commit();
        migrateAgain(a);
        // the live kind keeps its own note; the retired key does not overwrite it
        assertEquals("night", a.db().getNote("2026-12-04", 1, 0));
    }
}
