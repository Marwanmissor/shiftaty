package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Roster photos in a backup: a zip with shifts.json and photos/<name>, restored all or nothing. Synthetic bytes and
 * synthetic hospitals only; the photo files are never decoded here.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class PhotoBackupTest {

    static void write(File f, String s) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), s.getBytes(StandardCharsets.UTF_8));
    }

    static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    static List<String> names(File dir) {
        List<String> out = new ArrayList<>();
        String[] ns = dir.list();
        if (ns != null) out.addAll(Arrays.asList(ns));
        Collections.sort(out);
        return out;
    }

    static byte[] zip(String[][] entries) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(bo)) {
            for (String[] e : entries) {
                z.putNextEntry(new ZipEntry(e[0]));
                z.write(e[1].getBytes(StandardCharsets.UTF_8));
                z.closeEntry();
            }
        }
        return bo.toByteArray();
    }

    static final String SHIFTS = "{\"app\":\"shifts-planner\",\"v\":2,\"time\":1,\"data\":{\"d_2026-12-03\":{\"t\":\"s\",\"v\":\"00\"}}}";

    /** Photos go out in the zip and come back the same, byte for byte. */
    @Test public void photosSurviveABackupAndARestore() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        write(RosterPhoto.file(a, 1, "2026-12"), "PHOTO-ONE");
        write(RosterPhoto.file(a, 2, "2026-11"), "PHOTO-TWO");
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        RosterPhoto.writeZip(a, bo, a.backupJson());
        RosterPhoto.deleteTree(RosterPhoto.photos(a));

        Object d = RosterPhoto.readStream(a, new ByteArrayInputStream(bo.toByteArray()));
        assertTrue("the zip carries the data object", d instanceof JSONObject);
        assertEquals(Arrays.asList("1_2026-12.jpg", "2_2026-11.jpg"), names(RosterPhoto.staging(a)));
        RosterPhoto.swapIn(a);
        RosterPhoto.dropOld(a);
        assertEquals("PHOTO-ONE", read(RosterPhoto.file(a, 1, "2026-12")));
        assertEquals("PHOTO-TWO", read(RosterPhoto.file(a, 2, "2026-11")));
        assertFalse("nothing is left staged", RosterPhoto.staging(a).exists());
    }

    /** An entry outside the accepted names is ignored and never becomes a file, wherever it points. */
    @Test public void anEntryNamedOutsideTheRulesIsIgnored() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        byte[] z = zip(new String[][] {
            {"shifts.json", SHIFTS},
            {"../x", "evil"},
            {"photos/../x.jpg", "evil"},
            {"photos/1_2026-12.jpg", "ok"},
            {"photos/notes.txt", "no"}});
        RosterPhoto.readStream(a, new ByteArrayInputStream(z));
        assertFalse("no file outside the photos is written", new File(a.getFilesDir(), "x").exists());
        assertEquals("only the accepted photo is staged", Arrays.asList("1_2026-12.jpg"), names(RosterPhoto.staging(a)));
        RosterPhoto.discardStaged(a);
    }

    /** A restore cut off after the photos were swapped puts the old photos back on the next start. */
    @Test public void aCutOffRestoreBringsTheOldPhotosBack() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        SharedPreferences sp = a.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        write(RosterPhoto.file(a, 1, "2026-12"), "OLD");
        a.db().putDay("d", "2026-12-03", "00");
        a.writeJournal(a.db().exportAll(), new HashMap<>(sp.getAll()));

        byte[] z = zip(new String[][] {{"shifts.json", SHIFTS}, {"photos/1_2026-12.jpg", "NEW"}});
        RosterPhoto.readStream(a, new ByteArrayInputStream(z));
        RosterPhoto.swapIn(a);
        assertEquals("NEW", read(RosterPhoto.file(a, 1, "2026-12")));
        // the process dies here: the journal and photos.old are still on disk

        assertTrue(a.undoInterruptedRestore());
        assertEquals("the old photo is back", "OLD", read(RosterPhoto.file(a, 1, "2026-12")));
        assertFalse(RosterPhoto.old(a).exists());
        assertFalse(RosterPhoto.staging(a).exists());
    }

    /** A plain JSON backup, the kind 4.4.14 wrote, restores and leaves the photos on the phone alone. */
    @Test public void aPlainJsonBackupStillRestoresAndKeepsThePhotos() throws Exception {
        // the day is read back and has to be the file's own: a class that ran before this one in the same JVM left
        // a shift on it, and the test read two shifts where it expected one. The store starts empty here.
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        MainActivity a = BackupRollbackTest.open();
        write(RosterPhoto.file(a, 3, "2026-12"), "KEEP");
        Object d = RosterPhoto.readStream(a, new ByteArrayInputStream(SHIFTS.getBytes(StandardCharsets.UTF_8)));
        assertTrue(d instanceof JSONObject);
        assertFalse("a JSON file stages no photos", RosterPhoto.staging(a).exists());
        a.applyBackup((JSONObject) d);
        assertEquals("00", a.db().exportAll().get("d_2026-12-03"));
        assertEquals("KEEP", read(RosterPhoto.file(a, 3, "2026-12")));
    }
}
