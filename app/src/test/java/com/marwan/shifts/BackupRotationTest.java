package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/** The three-backup rotation: the newest three stay, older backups of ours go, nothing else is touched. */
public class BackupRotationTest {

    @Test public void onlyNamesTheAppWritesAreCandidates() {
        assertTrue(BackupRotation.ours("shifts-backup-2026-12-20.json"));
        assertTrue(BackupRotation.ours("shifts-backup-2026-12-20.zip"));
        assertFalse("another file", BackupRotation.ours("holiday-photo.jpg"));
        assertFalse("no date", BackupRotation.ours("shifts-backup-.json"));
        assertFalse("not a date", BackupRotation.ours("shifts-backup-my-roster.json"));
        assertFalse("a different app's backup", BackupRotation.ours("other-backup-2026-12-20.json"));
        assertFalse("no extension", BackupRotation.ours("shifts-backup-2026-12-20"));
    }

    @Test public void threeStayAndTheOlderOnesGo() {
        List<String> all = Arrays.asList(
                "shifts-backup-2026-11-01.json",
                "shifts-backup-2026-11-08.zip",
                "shifts-backup-2026-11-15.json",
                "shifts-backup-2026-11-22.json",
                "shifts-backup-2026-11-29.json",
                "holiday-photo.jpg");
        assertEquals("five of ours, three kept, the two oldest go",
                Arrays.asList("shifts-backup-2026-11-01.json", "shifts-backup-2026-11-08.zip"),
                BackupRotation.stale(all, 3));
    }

    @Test public void fewerThanThreeDeletesNothing() {
        assertTrue(BackupRotation.stale(Arrays.asList("shifts-backup-2026-12-20.json"), 3).isEmpty());
        assertTrue(BackupRotation.stale(Arrays.<String>asList(), 3).isEmpty());
    }

    @Test public void theFolderItselfKeepsThreeFiles() throws Exception {
        File dir = File.createTempFile("rotation", "");
        dir.delete();
        dir.mkdirs();
        for (int d = 10; d <= 15; d++) {
            File f = new File(dir, "shifts-backup-2026-12-" + d + ".json");
            java.io.FileOutputStream o = new java.io.FileOutputStream(f);
            o.write("{}".getBytes("UTF-8"));
            o.close();
        }
        File other = new File(dir, "notes.txt");
        java.io.FileOutputStream o = new java.io.FileOutputStream(other);
        o.write("keep me".getBytes("UTF-8"));
        o.close();

        ExportLayer.rotateDir(dir);

        String[] left = dir.list();
        assertEquals("three backups and the file that is not ours", 4, left.length);
        assertTrue(new File(dir, "shifts-backup-2026-12-13.json").exists());
        assertTrue(new File(dir, "shifts-backup-2026-12-14.json").exists());
        assertTrue(new File(dir, "shifts-backup-2026-12-15.json").exists());
        assertFalse(new File(dir, "shifts-backup-2026-12-10.json").exists());
        assertTrue("a file that is not a backup of ours is never deleted", other.exists());
    }
}
