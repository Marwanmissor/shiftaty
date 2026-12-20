package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Four hospitals, and a fifth that is refused rather than half-made.
 *
 * Every path that can add a hospital comes through createHospital, so the cap is one rule in one place: the first-run
 * step, «ضيف مستشفى تاني» inside it, and the settings list. A backup that carries more than four keeps four and names
 * the ones that did not come in, instead of dropping them quietly.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class HospitalCapTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity withFour() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1,2,3")
                .putString("h0", "صيدناوي").putString("h1", "الجوي").putString("h2", "الرحمة").putString("h3", "النور")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("htu_2", 12).putInt("htu_3", 12).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void aFifthHospitalIsRefusedAndTheFourStay() {
        MainActivity a = withFour();
        assertEquals("four hospitals", 4, a.hospitals().size());
        assertEquals("the fifth is refused", -1, a.createHospital());
        assertEquals("and nothing was added", 4, a.hospitals().size());
        assertNotNull("the message says why", a.getString(R.string.sb_hosp_max));
    }

    /** The first-run step stops at the cap instead of moving on to a record that was never made. */
    @Test public void theFirstRunStepStopsAtTheCap() throws Exception {
        MainActivity a = SetupShotTest.at(1, "ar", MainActivity.THEME_LIGHT);
        a.sp.edit().putString("hids", "0,1,2,3")
                .putString("h0", "صيدناوي").putString("h1", "الجوي").putString("h2", "الرحمة").putString("h3", "النور")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("htu_2", 12).putInt("htu_3", 12).commit();
        a.hidsC = null;
        a.setupPage = null;
        a.render();
        int stepBefore = a.sp.getInt(SetupScreen.K_STEP, -99);
        int idBefore = a.sp.getInt(SetupScreen.K_HID, -99);
        ((SetupScreen) a.setupPage).addHospital();
        assertEquals("the step does not move", stepBefore, a.sp.getInt(SetupScreen.K_STEP, -99));
        assertEquals("and it does not open a record that was never made", idBefore, a.sp.getInt(SetupScreen.K_HID, -99));
        assertEquals("still four", 4, a.hospitals().size());
    }

    /** A backup with five hospitals keeps four and says which one is not coming in. */
    @Test public void aBackupWithFiveKeepsFourAndNamesTheFifth() throws Exception {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        // the file is one object keyed by setting name, each entry carrying its type and its value
        org.json.JSONObject d = new org.json.JSONObject();
        String[][] vals = {{"hids", "0,1,2,3,4"}, {"h0", "صيدناوي"}, {"h1", "الجوي"},
                {"h2", "الرحمة"}, {"h3", "النور"}, {"h4", "المعادي"}};
        for (String[] v : vals) d.put(v[0], new org.json.JSONObject().put("t", "s").put("v", v[1]));
        java.util.List<String> adjusted = new java.util.ArrayList<>();
        java.util.LinkedHashMap<String, Object> prefs = new java.util.LinkedHashMap<>();
        java.util.LinkedHashMap<String, String> roster = new java.util.LinkedHashMap<>();
        ExportLayer.readBackup(d, prefs, roster, adjusted);
        assertEquals("four come in", "0,1,2,3", prefs.get("hids"));
        boolean said = false;
        for (String s : adjusted) if (s.contains("المعادي")) said = true;
        assertTrue("and the fifth is named in the report: " + adjusted, said);
    }
}
