package com.marwan.shifts;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The 4-to-5 merge folds duplicate rows into the first one. Its own doc says a nap is kept if any copy had one, but
 * the code let the last row read win: a duplicate written without a nap erased a real nap window that the first copy
 * carried. The nap is the thing a shift's hours are read from, so losing it changes the count.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NapMigrationTest {

    static long row(SQLiteDatabase db, String layer, String date, int kind, int hosp, int status, int nap) {
        ContentValues v = new ContentValues();
        v.put("layer", layer); v.put("date", date); v.put("kind", kind); v.put("hosp", hosp);
        v.put("status", status); v.put("nap", nap);
        return db.insert("shifts", null, v);
    }

    @Test public void aNapSurvivesADuplicateThatHasNone() {
        SQLiteDatabase db = RosterDb.get(RuntimeEnvironment.getApplication()).getWritableDatabase();
        db.execSQL("DROP INDEX IF EXISTS shifts_unique");
        db.delete("shifts", null, null);
        // the first copy carries the nap, the duplicate carries none
        long keep = row(db, "d", "2026-12-20", 0, 0, 0, 45);
        row(db, "d", "2026-12-20", 0, 0, 0, -1);
        RosterDb.upgradeTo5(db);
        Cursor c = db.rawQuery("SELECT id,nap FROM shifts WHERE layer='d' AND date='2026-12-20'", null);
        try {
            assertEquals("the duplicates folded into one row", 1, c.getCount());
            assertTrue(c.moveToFirst());
            assertEquals("and the row is the first one", keep, c.getLong(0));
            assertEquals("the nap the first copy carried survived", 45, c.getInt(1));
        } finally { c.close(); }
    }

    @Test public void aNapOnTheLaterCopyIsKeptWhenTheFirstHasNone() {
        SQLiteDatabase db = RosterDb.get(RuntimeEnvironment.getApplication()).getWritableDatabase();
        db.execSQL("DROP INDEX IF EXISTS shifts_unique");
        db.delete("shifts", null, null);
        row(db, "d", "2026-12-21", 0, 0, 0, -1);
        row(db, "d", "2026-12-21", 0, 0, 0, 60);
        RosterDb.upgradeTo5(db);
        Cursor c = db.rawQuery("SELECT nap FROM shifts WHERE layer='d' AND date='2026-12-21'", null);
        try {
            assertTrue(c.moveToFirst());
            assertEquals("a nap on any copy is a nap", 60, c.getInt(0));
        } finally { c.close(); }
    }
}
