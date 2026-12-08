package com.marwan.shifts;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * A roster written by 4.3.1 sits in a schema version 1 database. Opening it on 4.3.2 must run a real
 * migration that keeps every row, and must leave nothing behind that a later version could trip over.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MigrationTest {

    /** The database exactly as 4.3.1 left it: schema version 1, migration flag set, a status outside the 6 bits. */
    private static void oldDatabase(Context c) {
        File f = c.getDatabasePath("roster.db");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(f, null);
        db.execSQL("CREATE TABLE shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, layer TEXT NOT NULL, date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, status INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX shifts_day ON shifts(layer, date)");
        db.execSQL("CREATE TABLE notes(date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, note TEXT NOT NULL, PRIMARY KEY(date, kind, hosp))");
        db.execSQL("CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT)");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('d','2026-12-07',2,0,4)");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('d','2026-12-07',1,1,0)");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('r','2026-12-08',0,0,70)");
        db.execSQL("INSERT INTO notes(date,kind,hosp,note) VALUES('2026-12-07',2,0,'ليلتين ورا بعض')");
        db.execSQL("INSERT INTO meta(k,v) VALUES('migrated_v1','1')");
        db.setVersion(1);
        db.close();
    }

    @Test public void upgradeKeepsEveryShiftAndNote() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        oldDatabase(c);
        RosterDb db = RosterDb.get(c);
        assertNull("the migration must not fail", RosterDb.migrationError);
        assertEquals("2004,11", db.getDay("d_", "2026-12-07"));
        assertEquals("0006", db.getDay("r_", "2026-12-08"));   // 70 clamped to the six known bits, the row kept
        assertEquals("ليلتين ورا بعض", db.getNote("2026-12-07", 2, 0));
        assertEquals(RosterDb.DB_VERSION, db.getReadableDatabase().getVersion());
        Map<String, String> all = db.exportAll();
        assertEquals("2004,11", all.get("d_2026-12-07"));
        assertEquals("0006", all.get("r_2026-12-08"));
        assertEquals("ليلتين ورا بعض", all.get("n_2026-12-07_20"));
    }

    @Test public void openingAgainChangesNothing() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        oldDatabase(c);
        RosterDb.get(c).getDay("d_", "2026-12-07");
        RosterDb.reset();
        RosterDb again = RosterDb.get(c);
        assertEquals("2004,11", again.getDay("d_", "2026-12-07"));
        assertEquals(RosterDb.DB_VERSION, again.getReadableDatabase().getVersion());
    }

    @Test public void aFreshInstallIsAlreadyAtTheCurrentVersion() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        RosterDb db = RosterDb.get(c);
        assertEquals(RosterDb.DB_VERSION, db.getReadableDatabase().getVersion());
        db.putDay("d_", "2026-12-09", "2004");
        assertEquals("2004", db.getDay("d_", "2026-12-09"));
    }
}
