package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * DeepSeek's finding 4: a note carried no layer, so a note typed on a wish and a note on the same day's shift were one
 * row and each overwrote the other. Notes now belong to a layer, and this holds the four things that make that safe:
 * the migration rolls back when it fails, every old note lands on the roster layer with its text, a round trip keeps
 * the two layers apart, and an old backup with the single key shape still restores.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NoteLayerTest {

    /** A database shaped the way version 6 left it: notes with no layer column, three of them written. */
    private SQLiteDatabase v6(String name) {
        Context ctx = RuntimeEnvironment.getApplication();
        File f = ctx.getDatabasePath(name);
        if (f.exists()) f.delete();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(f, null);
        db.execSQL("CREATE TABLE notes(date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, note TEXT NOT NULL, PRIMARY KEY(date, kind, hosp))");
        db.execSQL("INSERT INTO notes VALUES('2026-10-01',0,0,'ملاحظة أولى')");
        db.execSQL("INSERT INTO notes VALUES('2026-10-02',1,0,'ملاحظة تانية')");
        db.execSQL("INSERT INTO notes VALUES('2026-10-03',0,10,'ملاحظة تالتة')");
        return db;
    }

    private static int count(SQLiteDatabase db, String sql) {
        Cursor c = db.rawQuery(sql, null);
        try { return c.moveToFirst() ? c.getInt(0) : -1; } finally { c.close(); }
    }

    @Test public void aFailedMigrationLeavesTheOldNotesUntouched() {
        SQLiteDatabase db = v6("notes-v6-fail.db");
        try {
            RosterDb.upgradeTo7ForTest(db, true);
            fail("the migration was told to fail");
        } catch (IllegalStateException expected) { /* the step threw, as a real failure would */ }
        assertEquals("all three notes are still there", 3, count(db, "SELECT count(*) FROM notes"));
        Cursor c = db.rawQuery("SELECT note FROM notes WHERE date='2026-10-03'", null);
        try {
            assertTrue("and their text is intact", c.moveToFirst());
            assertEquals("ملاحظة تالتة", c.getString(0));
        } finally { c.close(); }
        Cursor cols = db.rawQuery("PRAGMA table_info(notes)", null);
        try {
            boolean layer = false;
            while (cols.moveToNext()) if ("layer".equalsIgnoreCase(cols.getString(1))) layer = true;
            assertFalse("and the table was not rebuilt", layer);
        } finally { cols.close(); }
        db.close();
    }

    @Test public void everyOldNoteLandsOnTheRosterLayerWithItsText() {
        SQLiteDatabase db = v6("notes-v6-ok.db");
        try {
            RosterDb.upgradeTo7ForTest(db, false);
            assertEquals("all three notes moved", 3, count(db, "SELECT count(*) FROM notes"));
            assertEquals("all three on the roster layer", 3, count(db, "SELECT count(*) FROM notes WHERE layer='d'"));
            assertEquals("nothing on the wish layer", 0, count(db, "SELECT count(*) FROM notes WHERE layer='r'"));
            Cursor c = db.rawQuery("SELECT note FROM notes WHERE layer='d' AND date='2026-10-02'", null);
            try {
                assertTrue("the text came with it", c.moveToFirst());
                assertEquals("ملاحظة تانية", c.getString(0));
            } finally { c.close(); }
        } finally { db.close(); }
    }

    @Test public void aWishNoteAndARosterNoteKeepTheirOwnLayersThroughABackup() {
        RosterDb db = RosterDb.get(RuntimeEnvironment.getApplication());
        db.replaceAll(new LinkedHashMap<String, String>());
        db.setNote("d", "2026-10-05", 0, 0, "ملاحظة الروستر");
        db.setNote("r", "2026-10-05", 0, 0, "ملاحظة الرغبة");
        assertEquals("the roster note is on the roster layer", "ملاحظة الروستر", db.getNote("d", "2026-10-05", 0, 0));
        assertEquals("and the wish note is on the wish layer", "ملاحظة الرغبة", db.getNote("r", "2026-10-05", 0, 0));
        Map<String, String> backup = db.exportAll();
        db.replaceAll(new LinkedHashMap<String, String>());
        assertEquals("the wipe took both", "", db.getNote("d", "2026-10-05", 0, 0));
        db.replaceAll(backup);
        assertEquals("the roster note came back on its own layer", "ملاحظة الروستر", db.getNote("d", "2026-10-05", 0, 0));
        assertEquals("and the wish note on its own", "ملاحظة الرغبة", db.getNote("r", "2026-10-05", 0, 0));
        db.close();
    }

    @Test public void anOldBackupWithTheSingleKeyStillRestoresOntoTheRosterLayer() {
        RosterDb db = RosterDb.get(RuntimeEnvironment.getApplication());
        Map<String, String> old = new LinkedHashMap<String, String>();
        old.put("n_2026-10-07_0a", "ملاحظة من نسخة قديمة");
        db.replaceAll(old);
        assertEquals("the old key restores onto the roster layer", "ملاحظة من نسخة قديمة", db.getNote("d", "2026-10-07", 0, 10));
        assertEquals("and nothing is invented on the wish layer", "", db.getNote("r", "2026-10-07", 0, 10));
        db.close();
    }
}
