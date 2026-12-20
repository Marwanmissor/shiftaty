package com.marwan.shifts;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * What a restore leaves behind. A file that names fewer hospitals than the phone holds used to write its settings
 * over the phone's and leave the missing hospitals' names, units, prices and targets in place, so the next hospital
 * to take that id came up with a stranger's name and a price he never set.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class StaleHospitalKeyTest {

    static MainActivity app() {
        MainActivity a = Beta1CountingTest.install("0,1,2");
        a.sp.edit().clear().putString("hids", "0,1,2")
                .putString("h0", "A").putString("he0", "A Hospital")
                .putString("h2", "C").putString("he2", "C Hospital")
                .putInt("htu_2", 18).putInt("htl_2", 240).putString("htype_2", "shift")
                .putInt("ht_2_2026-12-01", 180).putInt("wlh_2", 40).putInt("hp2", 1)
                .putInt("theme", 1).commit();
        a.hidsC = null;
        return a;
    }

    /** The file names two hospitals; the third one's settings do not survive it. */
    @Test public void aRestoreClearsTheHospitalsTheFileDoesNotName() throws Exception {
        MainActivity a = app();
        // the file: the same phone with two hospitals only
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        JSONObject doc = new JSONObject(ExportLayer.backupJson(org.robolectric.RuntimeEnvironment.getApplication()))
                .getJSONObject("data");
        // back to three on the phone, then restore the two-hospital file over it
        a.sp.edit().putString("hids", "0,1,2").putString("h2", "C").putString("he2", "C Hospital")
                .putInt("htu_2", 18).putInt("htl_2", 240).putString("htype_2", "shift")
                .putInt("ht_2_2026-12-01", 180).putInt("wlh_2", 40).putInt("hp2", 1).commit();
        a.hidsC = null;
        a.applyBackup(doc);
        assertEquals("two hospitals after the restore", "0,1", a.sp.getString("hids", ""));
        assertNull("the third hospital's short name", a.sp.getString("h2", null));
        assertNull("its full name", a.sp.getString("he2", null));
        assertNull("its unit", a.sp.getAll().get("htu_2"));
        assertNull("its target hours", a.sp.getAll().get("htl_2"));
        assertNull("how it pays him", a.sp.getString("htype_2", null));
        assertNull("its target for a period", a.sp.getAll().get("ht_2_2026-12-01"));
        assertNull("its weekly limit", a.sp.getAll().get("wlh_2"));
        assertNull("and its Beta-1 roster record", a.sp.getAll().get("hp2"));
        assertEquals("and the hospitals the file does name keep theirs", "A", a.sp.getString("h0", ""));
        assertEquals("the app's own setting is untouched", 1, a.sp.getInt("theme", 0));
    }

    /** A key that names no hospital is not one of them: hids, hfilt and ht_hours all start with an h. */
    @Test public void keysThatNameNoHospitalAreNotTouched() {
        assertEquals(-1, ExportLayer.hospitalKeyId("hids"));
        assertEquals(-1, ExportLayer.hospitalKeyId("hfilt"));
        assertEquals(-1, ExportLayer.hospitalKeyId("ht_hours"));
        assertEquals(-1, ExportLayer.hospitalKeyId("hc"));
        assertEquals(-1, ExportLayer.hospitalKeyId("hp"));
        assertEquals(2, ExportLayer.hospitalKeyId("h2"));
        assertEquals(2, ExportLayer.hospitalKeyId("he2"));
        assertEquals(2, ExportLayer.hospitalKeyId("htu_2"));
        assertEquals(2, ExportLayer.hospitalKeyId("ht_2_2026-12-01"));
        assertEquals(2, ExportLayer.hospitalKeyId("htype_2"));
        assertEquals(11, ExportLayer.hospitalKeyId("hs_11_2026-12-01"));
        // hp carries its hospital's number like every other per-hospital key: a pattern that matched the bare "hp"
        // and left "3" over would fail here
        assertEquals(3, ExportLayer.hospitalKeyId("hp3"));
        assertEquals(12, ExportLayer.hospitalKeyId("hp12"));
        assertEquals(-1, ExportLayer.hospitalKeyId("hpx"));
    }
}
