package com.marwan.shifts;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A backup file can carry a number the screens cannot show. It used to be clamped into range with no word to
 * him, so a restored hospital could quietly change roster or lose its unit. Every adjustment is now recorded
 * and reported in the restore message.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class RestoreClampTest {

    private static JSONObject num(String k, int v) throws Exception {
        return new JSONObject().put("t", "i").put("v", v);
    }

    @Test public void aValueOutsideItsRangeIsRecordedWithWhatItBecame() throws Exception {
        JSONObject d = new JSONObject();
        d.put("hr2", num("hr2", 40));       // a roster id past the last record
        d.put("htu_1", num("htu_1", 20));   // a unit that is neither 12 nor 24
        d.put("target", num("target", 24));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        List<String> adjusted = new ArrayList<>();

        ExportLayer.readBackup(d, prefs, roster, adjusted);

        assertEquals("the value written is the one in range", DataLayer.MAX_IDS, prefs.get("hr2"));
        assertEquals(12, prefs.get("htu_1"));
        assertEquals(24, prefs.get("target"));
        assertEquals("only the two that moved are recorded", 2, adjusted.size());
        assertTrue(adjusted.get(0).startsWith("hr2: 40 -> "));
        assertTrue(adjusted.get(1).startsWith("htu_1: 20 -> 12"));
    }

    @Test public void aFileInsideEveryRangeReportsNothing() throws Exception {
        JSONObject d = new JSONObject();
        d.put("hr2", num("hr2", 2));
        d.put("htu_1", num("htu_1", 24));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        List<String> adjusted = new ArrayList<>();
        ExportLayer.readBackup(d, prefs, new LinkedHashMap<>(), adjusted);
        assertTrue("nothing was changed, so nothing is said", adjusted.isEmpty());
    }

    @Test public void theThreeArgumentFormStillReadsAFile() throws Exception {
        JSONObject d = new JSONObject();
        d.put("target", num("target", 24));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        ExportLayer.readBackup(d, prefs, new LinkedHashMap<>());
        assertEquals(24, prefs.get("target"));
    }
}
