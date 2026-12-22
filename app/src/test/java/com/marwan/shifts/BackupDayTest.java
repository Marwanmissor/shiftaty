package com.marwan.shifts;

import java.util.LinkedHashMap;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The restore check on a day value. One bad day used to drop the whole backup, so each day is judged on its own:
 * two shifts and a nap survives, and a value that is not shifts at all is refused by itself.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class BackupDayTest {

    /** A day carrying two shifts and a nap survives the restore check instead of being dropped. */
    @Test public void aDayWithTwoShiftsAndANapSurvivesTheBackup() throws Exception {
        JSONObject d = new JSONObject();
        d.put("d_2026-12-07", new JSONObject().put("t", "s").put("v", "10n1,00"));
        d.put("d_2026-12-08", new JSONObject().put("t", "s").put("v", "10"));
        d.put("d_2026-12-09", new JSONObject().put("t", "s").put("v", "!!"));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        ExportLayer.readBackup(d, prefs, roster);
        assertEquals("10n1,00", roster.get("d_2026-12-07"));
        assertEquals("10", roster.get("d_2026-12-08"));
        assertNull("a day value that is not shifts is still refused", roster.get("d_2026-12-09"));
        // and the app reads it back as the two shifts it is
        assertEquals(2, ShiftStore.parseAll("10n1,00").size());
    }

    /**
     * Item 2's answer flag rides on the end of the entry, and the restore check carried the nap and the leave token
     * but not the answer: a night answered «في الميعاد» was stored "10a", failed the pattern, and the day was dropped
     * in silence.
     */
    @Test public void anAnsweredDaySurvivesTheBackup() throws Exception {
        String v = ShiftStore.encode(java.util.Arrays.asList(ShiftStore.withAnswer(new int[]{1, 0, 0, -1}, true)));
        assertEquals("the answer is the last token of the entry", "10a", v);
        JSONObject d = new JSONObject();
        d.put("d_2026-12-07", new JSONObject().put("t", "s").put("v", v));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        ExportLayer.readBackup(d, prefs, roster);
        assertEquals("an answered night is restored, not skipped", v, roster.get("d_2026-12-07"));
        java.util.List<int[]> back = ShiftStore.parseAll(v);
        assertEquals(1, back.size());
        assertTrue("and it still reads as answered", ShiftStore.answerFlag(back.get(0)));
    }

    /** The whole way round: a shift answered in the app, into its own backup file, and back out of it. */
    @Test public void anAnsweredShiftComesBackFromTheAppsOwnBackup() throws Exception {
        MainActivity a = Beta1CountingTest.install("0");
        String k = a.key(a.today());
        a.saveShifts(k, java.util.Arrays.asList(ShiftStore.withAnswer(new int[]{0, 0, 0, -1}, true)));
        // the file is {app, v, time, data}, and the data object is what a restore reads
        JSONObject file = new JSONObject(a.backupJson()).getJSONObject("data");
        JSONObject entry = file.optJSONObject("d_" + k);
        assertNotNull("the day is in the file", entry);
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        ExportLayer.readBackup(file, prefs, roster);
        assertEquals("the day the app wrote is the day the restore keeps", entry.getString("v"), roster.get("d_" + k));
        assertTrue("and the answer is still on it", ShiftStore.parseAnswered(roster.get("d_" + k)));
    }
}
