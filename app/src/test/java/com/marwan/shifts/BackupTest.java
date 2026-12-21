package com.marwan.shifts;

import static org.junit.Assert.*;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;

/**
 * A backup he cannot restore is worse than no backup, so the file the app writes is read back by the code that
 * restores it, and what comes out has to be what went in. These tests are the round trip: the real writer on one
 * side, the real reader on the other, and nothing hand-built in between where it can be avoided.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BackupTest {

    static android.content.SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", 0);
    }

    static JSONObject file() throws Exception {
        return new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication())).getJSONObject("data");
    }

    static LinkedHashMap<String, Object> prefsOf(JSONObject doc, LinkedHashMap<String, String> roster) throws Exception {
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        ExportLayer.readBackup(doc, prefs, roster);
        return prefs;
    }

    /** A target kept in hours stays hours. Forcing the old shifts-to-hours migration on it multiplied it by twelve. */
    @Test public void aRealHourTargetComesBackAsHours() throws Exception {
        sp().edit().clear().putInt("htl_0", 24).putInt("htu_0", 12).putInt("htl_1", 18)
                .putBoolean("ht_hours", true).commit();
        JSONObject doc = file();
        assertTrue("the file says its targets are hours, so a restore can tell", doc.has("ht_hours"));
        LinkedHashMap<String, Object> prefs = prefsOf(doc, new LinkedHashMap<>());
        assertEquals("24 hours comes back 24, not 288", 24, prefs.get("htl_0"));
        assertEquals(18, prefs.get("htl_1"));
        assertEquals(Boolean.TRUE, prefs.get("ht_hours"));
    }

    /** A day with a nap on it is a day, not corruption: the old filter dropped the whole day. */
    @Test public void aDayWithANapSurvivesTheRoundTrip() throws Exception {
        RosterDb.get(RuntimeEnvironment.getApplication()).putDay("d", "2026-12-10", "10n1");
        JSONObject doc = file();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        prefsOf(doc, roster);
        assertEquals("the nap day is in the file and comes back whole", "10n1", roster.get("d_2026-12-10"));
    }

    /** A value that is not a day is still refused, so the wider pattern did not open the door to anything. */
    @Test public void aDayThatIsNotADayIsStillRefused() throws Exception {
        JSONObject doc = new JSONObject()
                // "x" is the app's own leave flag now, so the junk case is a letter it never writes
                .put("d_2026-12-11", new JSONObject().put("t", "s").put("v", "10n1z"))
                .put("d_2026-12-12", new JSONObject().put("t", "s").put("v", "hello"))
                .put("d_2026-12-13", new JSONObject().put("t", "s").put("v", "1004"));
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        prefsOf(doc, roster);
        assertFalse("a nap token with junk after it is refused", roster.containsKey("d_2026-12-11"));
        assertFalse(roster.containsKey("d_2026-12-12"));
        assertEquals("a plain day still restores", "1004", roster.get("d_2026-12-13"));
    }

    /** No target at all is a real value: clamping it up to twelve handed every hospital 144 hours on restore. */
    @Test public void aZeroTargetComesBackZero() throws Exception {
        assertEquals(0, BackupKeys.clamp("target", 0));
        JSONObject doc = new JSONObject().put("target", new JSONObject().put("t", "i").put("v", 0));
        LinkedHashMap<String, Object> prefs = prefsOf(doc, new LinkedHashMap<>());
        assertEquals("zero stays zero, so no hospital is given a target it never had", 0, prefs.get("target"));
    }

    /** A file from before the marker still says its targets are shifts, so the migration has to run on it. */
    @Test public void anOldFileWithoutTheMarkerStillMigrates() throws Exception {
        JSONObject doc = new JSONObject().put("htl_0", new JSONObject().put("t", "i").put("v", 24));
        LinkedHashMap<String, Object> prefs = prefsOf(doc, new LinkedHashMap<>());
        assertFalse("an old file carries no marker", Boolean.TRUE.equals(prefs.get("ht_hours")));
    }

    /**
     * The reading places live under x_ names, and only x_tasbih used to be carried: a restore on a new phone lost the
     * last dhikr and the last page of the Quran without a word. Every x_ tool key travels now.
     */
    @Test public void theReadingPlacesTravelWithTheBackup() throws Exception {
        sp().edit().clear().putString("x_quran", "2|255").putString("x_azkar", "3|7")
                .putString("x_tasbih", "{\"n\":33}").commit();
        JSONObject doc = file();
        assertTrue(doc.has("x_quran"));
        assertTrue(doc.has("x_azkar"));
        LinkedHashMap<String, Object> prefs = prefsOf(doc, new LinkedHashMap<>());
        assertEquals("2|255", prefs.get("x_quran"));
        assertEquals("3|7", prefs.get("x_azkar"));
    }

    /**
     * The confirm used to count the file's own keys, so it counted entries the reader skips and the restore never
     * wrote. What it counts now is what the reader hands the restore.
     */
    @Test public void theCountIsWhatARestoreWouldWrite() throws Exception {
        sp().edit().clear().putString("lang", "ar").putString("x_quran", "1|1").commit();
        JSONObject doc = file();
        doc.put("not_a_setting", new JSONObject().put("t", "s").put("v", "junk"));
        doc.put("theme", new JSONObject().put("t", "i").put("v", 9));
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        LinkedHashMap<String, Object> prefs = prefsOf(doc, roster);
        assertEquals("only the two settings that apply are counted", 2, prefs.size());
        assertFalse("the junk key is not applied", prefs.containsKey("not_a_setting"));
        assertFalse("and the look stays what it is on this phone", prefs.containsKey("theme"));
        assertTrue("the file itself holds more keys than the count", doc.length() > prefs.size() + roster.size());
    }
}
