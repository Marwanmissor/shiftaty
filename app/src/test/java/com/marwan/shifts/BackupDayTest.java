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
}
