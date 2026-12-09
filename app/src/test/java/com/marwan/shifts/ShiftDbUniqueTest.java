package com.marwan.shifts;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * One row per shift per day. The shifts table had no unique key, so a restore that ran twice - or an old build
 * writing the same shift twice - left two rows for one shift: the month drew it twice and counted its hours twice.
 * The 4 -> 5 step folds the copies together and then puts the index on, because an index cannot be created over a
 * table that still holds duplicates.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class ShiftDbUniqueTest {

    /** A version-4 table with two copies of one shift, one carrying a mark and one carrying a nap. */
    static SQLiteDatabase v4WithDuplicates() {
        SQLiteDatabase db = SQLiteDatabase.create(null);
        db.execSQL("CREATE TABLE shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, layer TEXT NOT NULL, date TEXT NOT NULL,"
                + " kind INTEGER NOT NULL, hosp INTEGER NOT NULL, status INTEGER NOT NULL DEFAULT 0,"
                + " nap INTEGER NOT NULL DEFAULT -1)");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status,nap) VALUES('d','2026-12-07',0,1,0,-1)");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status,nap) VALUES('d','2026-12-07',0,1," + ShiftStore.ST_LEAVE + ",-1)");
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status,nap) VALUES('d','2026-12-07',0,1,0,1)");
        // a different hospital on the same day is a different shift and has to stay
        db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status,nap) VALUES('d','2026-12-07',0,2,0,-1)");
        return db;
    }

    @Test public void theCopiesAreFoldedAndTheIndexGoesOn() {
        SQLiteDatabase db = v4WithDuplicates();
        RosterDb.upgradeTo5(db);
        assertEquals("three copies of one shift are one row, and the other hospital keeps its own", 2,
                count(db, "SELECT COUNT(*) FROM shifts"));
        Cursor c = db.rawQuery("SELECT status,nap FROM shifts WHERE hosp=1", null);
        try {
            assertTrue(c.moveToFirst());
            assertEquals("the mark the copy carried is kept", ShiftStore.ST_LEAVE, c.getInt(0));
            assertEquals("and so is the nap", 1, c.getInt(1));
        } finally { c.close(); }
    }

    @Test public void aSecondCopyCannotBeWritten() {
        SQLiteDatabase db = v4WithDuplicates();
        RosterDb.upgradeTo5(db);
        try {
            db.execSQL("INSERT INTO shifts(layer,date,kind,hosp,status,nap) VALUES('d','2026-12-07',0,1,0,-1)");
            fail("the same shift on the same day is refused by the table now");
        } catch (android.database.sqlite.SQLiteConstraintException expected) { }
    }

    @Test public void runningItTwiceChangesNothing() {
        SQLiteDatabase db = v4WithDuplicates();
        RosterDb.upgradeTo5(db);
        RosterDb.upgradeTo5(db);
        assertEquals(2, count(db, "SELECT COUNT(*) FROM shifts"));
    }

    static int count(SQLiteDatabase db, String sql) {
        Cursor c = db.rawQuery(sql, null);
        try { return c.moveToFirst() ? c.getInt(0) : -1; } finally { c.close(); }
    }
}
