package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Muse's finding 5: the restore read numbers and booleans with getInt and getBoolean inside the same loop that skips
 * unreadable text one entry at a time, so one bad value threw and the whole file restored nothing. A file of five
 * hundred good entries and one corrupt one now restores the five hundred and names the one it dropped.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RestoreOneBadEntryTest {

    private static String day(int i) {
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.JANUARY, 1, 12, 0, 0);
        c.add(Calendar.DAY_OF_MONTH, i);
        return MainActivity.key(c);
    }

    @Test public void oneCorruptEntryDoesNotCostTheWholeFile() throws Exception {
        JSONObject doc = new JSONObject();
        for (int i = 0; i < 500; i++) doc.put("d_" + day(i), new JSONObject().put("t", "s").put("v", "0000"));
        // one number the file cannot give: a string where an int belongs
        doc.put("target", new JSONObject().put("t", "i").put("v", "مش رقم"));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        List<String> adjusted = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        ExportLayer.readBackup(doc, prefs, roster, adjusted, skipped);
        assertEquals("every good day came in", 500, roster.size());
        assertEquals("the corrupt entry is named", 1, skipped.size());
        assertTrue("and it is the one that was bad", skipped.get(0).startsWith("target"));
        assertFalse("it did not land in the settings", prefs.containsKey("target"));
    }

    @Test public void aGoodFileNamesNothing() throws Exception {
        JSONObject doc = new JSONObject().put("d_" + day(0), new JSONObject().put("t", "s").put("v", "0000"))
                .put("target", new JSONObject().put("t", "i").put("v", 17));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        List<String> skipped = new ArrayList<>();
        ExportLayer.readBackup(doc, prefs, roster, new ArrayList<String>(), skipped);
        assertTrue("nothing was skipped", skipped.isEmpty());
        assertEquals("and the number came in", 17, prefs.get("target"));
    }
}
