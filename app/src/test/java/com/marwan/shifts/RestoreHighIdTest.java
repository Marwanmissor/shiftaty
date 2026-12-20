package com.marwan.shifts;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A restore must not touch a hospital the file names. The file names hospitals by their id character ("a" is record
 * 10) and hospitalKeyId answers in the decimal id, so the two were compared in different forms and every hospital
 * from the eleventh on was treated as one the file had left out: its name, colour, unit, price and targets were
 * deleted by a restore that carried them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RestoreHighIdTest {

    @Test public void aFileThatNamesHighIdsKeepsTheirSettings() throws Exception {
        // records 10, 11 and 35: the characters a, b and z
        MainActivity a = Beta1CountingTest.install("a,b,z");
        a.sp.edit().clear().putString("hids", "a,b,z")
                .putString("h10", "Ten").putString("he10", "Ten Hospital")
                .putInt("htu_10", 12).putInt("htl_10", 192).putString("htype_10", "shift")
                .putString("h11", "Eleven").putInt("htu_11", 24).putInt("hp11", 1)
                .putString("h35", "Last").putString("he35", "Last Hospital").putInt("wlh_35", 40)
                .putInt("theme", 1).commit();
        a.hidsC = null;
        JSONObject doc = new JSONObject(ExportLayer.backupJson(org.robolectric.RuntimeEnvironment.getApplication()))
                .getJSONObject("data");
        a.applyBackup(doc);
        assertEquals("the file's own hospitals survive the restore", "a,b,z", a.sp.getString("hids", ""));
        assertEquals("record 10 keeps its short name", "Ten", a.sp.getString("h10", ""));
        assertEquals("and its full name", "Ten Hospital", a.sp.getString("he10", ""));
        assertEquals("and its unit", 12, a.sp.getInt("htu_10", 0));
        assertEquals("and its target", 192, a.sp.getInt("htl_10", 0));
        assertEquals("record 11 keeps its unit", 24, a.sp.getInt("htu_11", 0));
        assertEquals("record 35 keeps its weekly limit", 40, a.sp.getInt("wlh_35", 0));
        assertEquals("and the app's own setting is untouched", 1, a.sp.getInt("theme", 0));
    }
}
