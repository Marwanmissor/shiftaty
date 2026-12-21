package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Muse's finding 1, the worst of the four: the restore reader's pattern for a day allowed kind, hospital, status and
 * a nap but not the "x" the app writes for the leave make-up flag, so every deducted-leave day was thrown away as a
 * corrupt value on restore. He would have backed up, restored on a new phone, and found those days gone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class RestoreLeaveFlagTest {

    private JSONObject s(String v) throws Exception { return new JSONObject().put("t", "s").put("v", v); }

    private LinkedHashMap<String, String> read(JSONObject doc) throws Exception {
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        ExportLayer.readBackup(doc, prefs, roster, new ArrayList<String>());
        return roster;
    }

    @Test public void aDeductedLeaveDaySurvivesARestore() throws Exception {
        JSONObject doc = new JSONObject().put("d_2026-12-01", s("0016x"));
        LinkedHashMap<String, String> roster = read(doc);
        assertEquals("the day is in the restored roster", "0016x", roster.get("d_2026-12-01"));
        List<int[]> l = ShiftStore.parseAll(roster.get("d_2026-12-01"));
        assertEquals("one shift", 1, l.size());
        assertTrue("and it still carries the deducted flag", l.get(0).length > 4 && l.get(0)[4] == ShiftStore.LEAVE_DEDUCTED);
    }

    @Test public void aNightWithANapAndTheFlagSurvivesToo() throws Exception {
        JSONObject doc = new JSONObject().put("d_2026-12-02", s("10n1x,00"));
        LinkedHashMap<String, String> roster = read(doc);
        assertNotNull("the day with a nap and the flag is kept", roster.get("d_2026-12-02"));
        List<int[]> l = ShiftStore.parseAll(roster.get("d_2026-12-02"));
        assertEquals("two shifts", 2, l.size());
        assertEquals("the nap came with it", 1, l.get(0)[3]);
        assertEquals("and the flag", ShiftStore.LEAVE_DEDUCTED, l.get(0)[4]);
    }

    @Test public void aPlainDayStillReads() throws Exception {
        LinkedHashMap<String, String> roster = read(new JSONObject().put("d_2026-12-03", s("0016,00")));
        assertEquals("a day without the flag is unchanged", "0016,00", roster.get("d_2026-12-03"));
    }
}
