package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the weekly rotation is allowed to delete in the folder he picked.
 *
 * The delete used to name a file by looking its display name up again with a selection. A provider that ignores that
 * selection answers with the folder's first child instead, so the delete could land on a file of his own. The ids now
 * come from one listing, each next to the name the provider reported for it, and these hold that: a file that is not
 * one of our backups never has its id returned, whatever else is in the folder.
 */
public class BackupDeleteTest {

    private static Map<String, String> folder(String... nameIdPairs) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (int i = 0; i + 1 < nameIdPairs.length; i += 2) m.put(nameIdPairs[i], nameIdPairs[i + 1]);
        return m;
    }

    @Test public void onlyTheOlderBackupsIdsComeBack() {
        Map<String, String> f = folder(
                "shifts-backup-2026-11-01.json", "id-01",
                "shifts-backup-2026-11-08.zip", "id-08",
                "shifts-backup-2026-11-15.json", "id-15",
                "shifts-backup-2026-11-22.json", "id-22",
                "shifts-backup-2026-11-29.json", "id-29",
                "holiday-photo.jpg", "id-photo");
        assertEquals("the two oldest of ours, by their own ids",
                Arrays.asList("id-01", "id-08"), ExportLayer.idsToDelete(f));
    }

    @Test public void hisOwnFilesNeverComeBackEvenWhenTheySitFirst() {
        // the folder the provider lists first is his own file: nothing in this map is a backup of ours
        Map<String, String> f = folder(
                "holiday-photo.jpg", "id-photo",
                "lease.pdf", "id-lease",
                "shifts-backup-draft.json", "id-draft",
                "notes.txt", "id-notes");
        assertTrue("a folder of his own files is left alone", ExportLayer.idsToDelete(f).isEmpty());
    }

    @Test public void aStaleNameWithNoIdIsSkippedNotGuessed() {
        Map<String, String> f = folder(
                "shifts-backup-2026-01-01.json", null,
                "shifts-backup-2026-02-01.json", "id-02",
                "shifts-backup-2026-03-01.json", "id-03",
                "shifts-backup-2026-04-01.json", "id-04",
                "shifts-backup-2026-05-01.json", "id-05");
        // the two oldest are stale; the oldest has no id to delete by, so only the second one goes
        assertEquals("only the ids that were reported", Arrays.asList("id-02"), ExportLayer.idsToDelete(f));
    }

    @Test public void nothingToDoWhenThereAreThreeOrFewer() {
        assertTrue(ExportLayer.idsToDelete(folder(
                "shifts-backup-2026-12-01.json", "id-a",
                "shifts-backup-2026-12-08.json", "id-b")).isEmpty());
        assertTrue(ExportLayer.idsToDelete(null).isEmpty());
    }

    @Test public void aDeletionNeverNamesANameItDidNotList() {
        Map<String, String> f = folder("shifts-backup-2026-01-01.json", "id-01");
        List<String> ids = ExportLayer.idsToDelete(f);
        assertFalse("a kept backup is not deleted", ids.contains("id-01"));
    }
}
