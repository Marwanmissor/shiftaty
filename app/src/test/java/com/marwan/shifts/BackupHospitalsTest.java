package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;

/**
 * What a restore does with the hospital list. A file that carries none must leave the phone's hospitals alone, and a
 * file that carries more than a roster holds keeps four and names the rest.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BackupHospitalsTest {

    static JSONObject file() throws Exception {
        return new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication())).getJSONObject("data");
    }

    static LinkedHashMap<String, Object> prefs(JSONObject doc) throws Exception {
        LinkedHashMap<String, Object> p = new LinkedHashMap<String, Object>();
        ExportLayer.readBackup(doc, p, new LinkedHashMap<String, String>());
        return p;
    }

    @Test public void aFileWithNoHospitalListWritesNone() throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("shifts", 0);
        sp.edit().clear().putString("lang", "ar").commit();
        JSONObject doc = file();
        assertFalse("the file itself carries no list", doc.has("hids"));
        assertFalse("so a restore must not write one", prefs(doc).containsKey("hids"));
    }

    @Test public void fiveHospitalsKeepFourAndSayWhich() throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("shifts", 0);
        sp.edit().clear().putString("lang", "ar").commit();
        JSONObject doc = file();
        doc.put("hids", new JSONObject().put("t", "s").put("v", "0,1,2,3,4"));
        for (int i = 0; i < 5; i++) doc.put("h" + i, new JSONObject().put("t", "s").put("v", "hosp" + i));
        java.util.List<String> said = new java.util.ArrayList<String>();
        LinkedHashMap<String, Object> p = new LinkedHashMap<String, Object>();
        ExportLayer.readBackup(doc, p, new LinkedHashMap<String, String>(), said);
        assertEquals("four come in", "0,1,2,3", p.get("hids"));
        assertTrue("and the fifth is named in the report: " + said, said.size() > 0);
    }
}
