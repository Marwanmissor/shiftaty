package com.marwan.shifts;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A wish note is n_r_<date>_<kind><hosp>, and the backup's key table only knew n_<date>_<kind><hosp>: the wish note
 * came back as type 0 and was skipped, so a restore on a new phone lost every note he had written on a wish.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WishNoteBackupTest {

    @Test public void aWishNoteIsPartOfABackup() {
        assertEquals("a wish note is carried like any other note", 's', BackupKeys.type("n_r_2026-12-07_00"));
        assertEquals("and the roster note still is", 's', BackupKeys.type("n_2026-12-07_00"));
    }

    @Test public void aWishNoteSurvivesTheRestoreCheck() throws Exception {
        JSONObject d = new JSONObject();
        d.put("n_r_2026-12-07_00", new JSONObject().put("t", "s").put("v", "عايز نايت"));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        ExportLayer.readBackup(d, prefs, roster);
        assertTrue("the note is in the restored roster map", roster.containsKey("n_r_2026-12-07_00"));
        assertEquals("عايز نايت", roster.get("n_r_2026-12-07_00"));
    }
}
