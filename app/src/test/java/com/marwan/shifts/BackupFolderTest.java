package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * The backup he takes and the restore he asks for, both inside the app's own folder.
 *
 * «نسخ احتياطي» writes the copy straight into it, and «استرجاع» finds the newest one there by itself: no picker, no
 * choosing a file. The copy is written under a .tmp name and only given its real one once it reads back whole, so a
 * write that stopped half way is not a backup the app will offer him later.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BackupFolderTest {

    Context c;

    @Before public void fresh() {
        c = RuntimeEnvironment.getApplication();
        Sync.OFF = true;
        RosterDb.reset();
        sp().edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        File[] all = Store.backup(c).listFiles();
        if (all != null) for (File f : all) f.delete();
    }

    static SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    static File touch(File dir, String name, long when) throws Exception {
        dir.mkdirs();
        File f = new File(dir, name);
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[64]); }
        f.setLastModified(when);
        return f;
    }

    @Test public void theThreeFoldersSitUnderTheAppsOwnRoot() {
        assertEquals("backup", Store.backup(c).getName());
        assertEquals("updates", Store.update(c).getName());
        assertEquals("mushaf", Store.quran(c).getName());
        assertEquals("all of them under one root", Store.root(c), Store.backup(c).getParentFile());
        assertEquals(Store.root(c), Store.update(c).getParentFile());
        assertEquals(Store.root(c), Store.quran(c).getParentFile());
        File ext = c.getExternalFilesDir(null);
        if (ext != null) assertEquals("the folder a file manager can open", ext, Store.root(c));
    }

    @Test public void aBackupIsWrittenIntoThatFolderAndReadsBackAsABackup() throws Exception {
        File f = ExportLayer.writeKept(c, sp());
        assertNotNull("the copy was written", f);
        assertTrue("it is a file", f.isFile() && f.length() > 0);
        assertEquals("in the app's own backup folder", Store.backup(c), f.getParentFile());
        assertTrue("named with the date and the minute: " + f.getName(), BackupRotation.ours(f.getName()));
        assertTrue("and no .tmp is left behind", new File(f.getPath() + ".tmp").isFile() == false);
        // the reader that a restore uses reads what the writer wrote
        try (FileInputStream in = new FileInputStream(f)) {
            Object d = RosterPhoto.readStream(c, in);
            assertTrue(d instanceof JSONObject);
            // the reader hands back the document's data: the settings and the rosters a restore would write
            JSONObject data = (JSONObject) d;
            assertTrue("the copy carries the app's own values: " + data, data.length() > 0);
            assertTrue("his roster is in it: " + data, data.toString().contains("hids"));
        }
        assertEquals("and the copy counts as the last one he took", f, ExportLayer.newest(c));
    }

    @Test public void theNewestIsPickedByItsOwnTimeAndNotByItsName() throws Exception {
        File dir = Store.backup(c);
        long now = System.currentTimeMillis();
        touch(dir, "shiftaty-backup-2026-12-20-090000.json", now - 3_000_000L);
        File late = touch(dir, "shiftaty-backup-2026-12-19-200000.json", now - 1_000_000L);
        touch(dir, "shiftaty-backup-2026-12-21-080000.json", now - 2_000_000L);
        assertEquals("the last one written wins, whatever its name says", late, ExportLayer.newest(c));
    }

    @Test public void aHalfWrittenOrEmptyFileIsNeverTheOneRestored() throws Exception {
        File dir = Store.backup(c);
        long now = System.currentTimeMillis();
        File good = touch(dir, "shiftaty-backup-2026-12-20-090000.json", now - 3_000_000L);
        touch(dir, "shiftaty-backup-2026-12-20-100000.json.tmp", now);
        File empty = new File(dir, "shiftaty-backup-2026-12-20-110000.json");
        empty.createNewFile();
        empty.setLastModified(now);
        touch(dir, "notes.txt", now);
        assertEquals("the newest whole backup, not the newest file in the folder", good, ExportLayer.newest(c));
    }

    @Test public void theZipWinsWhenTwoCopiesCarryTheSameMinute() throws Exception {
        File dir = Store.backup(c);
        long when = System.currentTimeMillis() - 60_000L;
        File json = touch(dir, "shiftaty-backup-2026-12-20-090000.json", when);
        File zip = touch(dir, "shiftaty-backup-2026-12-20-090000.zip", when);
        assertEquals("the one that carries the photos", zip, ExportLayer.newest(c));
        assertFalse(json.equals(zip));
    }

    @Test public void anEmptyFolderHasNothingToRestore() {
        assertNull("nothing to offer, and the screen says so", ExportLayer.newest(c));
    }

    @Test public void onlyThreeCopiesAreKept() throws Exception {
        File dir = Store.backup(c);
        long now = System.currentTimeMillis();
        for (int i = 1; i <= 5; i++) {
            touch(dir, "shiftaty-backup-2026-12-1" + i + "-090000.json", now - (10 - i) * 60_000L);
        }
        ExportLayer.rotateDir(dir);
        String[] left = dir.list();
        assertNotNull(left);
        assertEquals("the last three stay", 3, left.length);
        for (String n : left) assertTrue("and the three newest: " + n, n.compareTo("shiftaty-backup-2026-12-13") >= 0);
    }
}
