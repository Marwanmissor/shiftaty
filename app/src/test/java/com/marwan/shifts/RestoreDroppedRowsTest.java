package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.LinkedHashMap;

/**
 * Muse's finding 12: the restore drops hospitals past the per-roster cap, and the loop that was meant to take their
 * shift rows with them read the settings map while the day strings live in the roster map, so it never ran. A dropped
 * hospital's rows came in on a day no screen would ever name.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RestoreDroppedRowsTest {

    private JSONObject s(String v) throws Exception { return new JSONObject().put("t", "s").put("v", v); }

    @Test public void aDroppedHospitalsRowsAndNotesGoWithIt() throws Exception {
        JSONObject doc = new JSONObject()
                // five hospitals in one roster, one more than the cap of four
                .put("hids", s("0,1,2,3,4"))
                .put("h0", s("أ")).put("h1", s("ب")).put("h2", s("ج")).put("h3", s("د")).put("h4", s("هـ"))
                .put("d_2026-12-01", s("00,01,02,03,04"))
                .put("n_2026-12-01_04", s("ملاحظة على الخامس"));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        ExportLayer.readBackup(doc, prefs, roster, new ArrayList<String>());
        assertEquals("four hospitals are kept", "0,1,2,3", prefs.get("hids"));
        assertEquals("the day keeps the four that stayed", "00,01,02,03", roster.get("d_2026-12-01"));
        assertFalse("and the dropped hospital's note went with it", roster.containsKey("n_2026-12-01_04"));
    }
}
