package com.marwan.shifts;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A backup carries the same rules as the sheet. Two hospitals in one roster cannot end up with one name, and a note
 * cannot come back longer than the box that types it: both are repaired or left out here, with a line in the report
 * the restore shows, and a good file comes through untouched.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class RestoreRulesTest {

    private LinkedHashMap<String, Object> read(JSONObject doc, LinkedHashMap<String, String> roster, List<String> adjusted) throws Exception {
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        ExportLayer.readBackup(doc, prefs, roster, adjusted);
        return prefs;
    }

    private JSONObject s(String v) throws Exception { return new JSONObject().put("t", "s").put("v", v); }
    private JSONObject i(int v) throws Exception { return new JSONObject().put("t", "i").put("v", v); }

    @Test public void twoHospitalsWithOneNameKeepOneOfThem() throws Exception {
        JSONObject doc = new JSONObject()
                .put("hids", s("0,1"))
                .put("h0", s("مستشفى النور")).put("hr0", i(1))
                .put("h1", s("مستشفى النور")).put("hr1", i(1));
        List<String> adjusted = new ArrayList<>();
        LinkedHashMap<String, Object> prefs = read(doc, new LinkedHashMap<String, String>(), adjusted);
        assertEquals("the first keeps its name", "مستشفى النور", prefs.get("h0"));
        assertFalse("the second does not come back with the same name", prefs.containsKey("h1"));
        assertTrue("and the restore says so", adjusted.toString().contains("h1"));
    }

    @Test public void theSameNameInAnotherRosterIsFine() throws Exception {
        JSONObject doc = new JSONObject()
                .put("hids", s("0,1"))
                .put("h0", s("مستشفى النور")).put("hr0", i(1)).put("htu_0", i(12))
                .put("h1", s("مستشفى النور")).put("hr1", i(2)).put("htu_1", i(12));
        List<String> adjusted = new ArrayList<>();
        LinkedHashMap<String, Object> prefs = read(doc, new LinkedHashMap<String, String>(), adjusted);
        assertEquals("both names stay, they are in different rosters", "مستشفى النور", prefs.get("h1"));
        assertTrue("nothing to report", adjusted.isEmpty());
    }

    @Test public void aNotePastTheCapIsLeftOut() throws Exception {
        StringBuilder longNote = new StringBuilder();
        for (int n = 0; n < 2500; n++) longNote.append('x');
        JSONObject doc = new JSONObject()
                .put("hids", s("0")).put("h0", s("مستشفى"))
                .put("n_2026-12-07_10", s(longNote.toString()))
                .put("n_2026-12-08_10", s("a short note"));
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        List<String> adjusted = new ArrayList<>();
        read(doc, roster, adjusted);
        assertNull("the long note is not loaded", roster.get("n_2026-12-07_10"));
        assertEquals("the short one is", "a short note", roster.get("n_2026-12-08_10"));
        assertTrue("and the restore says so", adjusted.toString().contains("note"));
    }

    @Test public void aHospitalWithoutAUnitIsReportedAndKeepsTwelve() throws Exception {
        JSONObject doc = new JSONObject().put("hids", s("0")).put("h0", s("مستشفى"));
        List<String> adjusted = new ArrayList<>();
        LinkedHashMap<String, Object> prefs = read(doc, new LinkedHashMap<String, String>(), adjusted);
        assertFalse("no unit is invented into the file", prefs.containsKey("htu_0"));
        assertTrue("but the restore says the twelve hours are the app's, not the file's",
                adjusted.toString().contains("htu_0"));
    }

    @Test public void aGoodFileComesThroughWhole() throws Exception {
        JSONObject doc = new JSONObject()
                .put("hids", s("0,1"))
                .put("h0", s("مستشفى أ")).put("htu_0", i(12))
                .put("h1", s("مستشفى ب")).put("htu_1", i(12))
                .put("n_2026-12-07_10", s("a short note"));
        List<String> adjusted = new ArrayList<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        LinkedHashMap<String, Object> prefs = read(doc, roster, adjusted);
        assertEquals("مستشفى ب", prefs.get("h1"));
        assertEquals("a short note", roster.get("n_2026-12-07_10"));
        assertTrue("nothing adjusted", adjusted.isEmpty());
    }
}
