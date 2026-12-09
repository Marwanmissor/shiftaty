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

    /** The database as 4.4.1 left it: version 2, with C shifts and leave days that 4.4.2 no longer offers. */
    private static void v2Database(Context c) {
        File f = c.getDatabasePath("roster.db");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(f, null);
        db.execSQL("CREATE TABLE shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, layer TEXT NOT NULL, date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, status INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX shifts_day ON shifts(layer, date)");
        db.execSQL("CREATE TABLE notes(date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, note TEXT NOT NULL, PRIMARY KEY(date, kind, hosp))");
        db.execSQL("CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT)");
        db.execSQL("INSERT INTO meta(k,v) VALUES('migrated_v1','1')");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('d','2026-12-01',7,0,0)");    // C
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('d','2026-12-02',4,0,0)");    // leave day
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('d','2026-12-03',7,1,4)");    // C at hospital 1, deducted
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('d','2026-12-03',1,1,0)");    // plus the night at that hospital
        db.execSQL("INSERT INTO notes(date,kind,hosp,note) VALUES('2026-12-01',7,0,'note on a C')");
        db.execSQL("INSERT INTO notes(date,kind,hosp,note) VALUES('2026-12-02',4,0,'note on a leave day')");
        db.setVersion(2);
        db.close();
    }

    /** 4.4.2 dropped C (it is the night shift) and the leave type (leave is an attendance status). */
    @Test public void retiredTypesBecomeTheSurvivingOnes() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        v2Database(c);
        RosterDb db = RosterDb.get(c);
        assertNull("the migration must not fail", RosterDb.migrationError);
        assertEquals("10", db.getDay("d_", "2026-12-01"));        // C is a night now
        assertEquals("3016", db.getDay("d_", "2026-12-02"));      // leave is an off day carrying the leave mark
        assertEquals("1104", db.getDay("d_", "2026-12-03"));      // the C and the night were one shift: one row, marks kept
        assertEquals("note on a C", db.getNote("2026-12-01", 1, 0));
        assertEquals("note on a leave day", db.getNote("2026-12-02", 3, 0));
        assertEquals("the leave day still counts as leave", java.util.Collections.singletonList("2026-12-02"), db.leaveDates(2026));
        assertEquals(RosterDb.DB_VERSION, db.getReadableDatabase().getVersion());
        // running it again changes nothing
        RosterDb.reset();
        RosterDb again = RosterDb.get(c);
        assertEquals("10", again.getDay("d_", "2026-12-01"));
        assertEquals("3016", again.getDay("d_", "2026-12-02"));
        assertEquals("1104", again.getDay("d_", "2026-12-03"));
    }

    @Test public void aFreshInstallIsAlreadyAtTheCurrentVersion() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        RosterDb db = RosterDb.get(c);
        assertEquals(RosterDb.DB_VERSION, db.getReadableDatabase().getVersion());
        db.putDay("d_", "2026-12-09", "2004");
        assertEquals("2004", db.getDay("d_", "2026-12-09"));
    }

    /** A 4.4.3 database has no nap column: opening it adds one, and every row it already holds reads as "no nap". */
    @Test public void theNapColumnIsAddedWithoutTouchingARow() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        File f = c.getDatabasePath("roster.db");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(f, null);
        db.execSQL("CREATE TABLE shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, layer TEXT NOT NULL, date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, status INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX shifts_day ON shifts(layer, date)");
        db.execSQL("CREATE TABLE notes(date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, note TEXT NOT NULL, PRIMARY KEY(date, kind, hosp))");
        db.execSQL("CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT)");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status) VALUES('d','2026-12-07',1,0,4)");
        db.execSQL("INSERT INTO meta(k,v) VALUES('migrated_v1','1')");
        db.setVersion(3);
        db.close();
        RosterDb r = RosterDb.get(c);
        assertNull(RosterDb.migrationError);
        assertEquals("1004", r.getDay("d_", "2026-12-07"));        // an old row has no nap, and says so
        r.putDay("d_", "2026-12-07", "1004n1");                     // a new one is kept, and survives the backup too
        assertEquals("1004n1", r.getDay("d_", "2026-12-07"));
        assertEquals("1004n1", r.exportAll().get("d_2026-12-07"));
    }
}
