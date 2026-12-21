package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

/**
 * Claude's finding 3: the four-hospital cap on a restore counted the file's whole hospital list instead of each
 * roster's, so a file that is legal per roster lost hospitals, and the dropped hospitals' shift rows and notes were
 * left behind pointing at a hospital the file no longer names.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RestorePerRosterCapTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static void hosp(SharedPreferences.Editor e, int id, String name, String rosters) {
        e.putString("h" + id, name).putString("hrs" + id, rosters).putInt("hr" + id, Integer.parseInt(rosters.split(",")[0]));
    }

    @Test public void theCapIsFourPerRosterAndDroppedRowsGoWithIt() throws Exception {
        SharedPreferences.Editor e = a.sp.edit().clear();
        e.putString("hids", "0,1,2,3,4,5");
        // roster 1 holds five hospitals (0..4), roster 2 holds two (3 and 5). Only the fifth of roster 1 is over.
        hosp(e, 0, "A", "1"); hosp(e, 1, "B", "1"); hosp(e, 2, "C", "1");
        hosp(e, 3, "D", "1,2"); hosp(e, 4, "E", "1"); hosp(e, 5, "F", "2");
        e.putInt("htu_0", 12).putInt("htu_1", 12).putInt("htu_2", 12).putInt("htu_3", 12).putInt("htu_4", 12).putInt("htu_5", 12);
        // a day with a shift at the hospital that must be dropped, and a note on it
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        e.putString("d_" + k, ShiftStore.encode(java.util.Arrays.asList(new int[]{0, 4, 0, 0}, new int[]{0, 3, 0, 0})));
        e.putString("n_" + k + "_04", "note on E");
        e.commit();
        a.hidsC = null;

        JSONObject doc = new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication())).getJSONObject("data");
        a.applyBackup(doc);

        String ids = a.sp.getString("hids", "");
        assertEquals("the fifth of roster one is out and the second roster keeps its own", "0,1,2,3,5", ids);
        assertFalse("the dropped hospital's name is gone", a.sp.contains("h4"));
        // the note is filtered where the file is read, which is where the decision is made
        java.util.LinkedHashMap<String, Object> readPrefs = new java.util.LinkedHashMap<>();
        java.util.LinkedHashMap<String, String> readRoster = new java.util.LinkedHashMap<>();
        ExportLayer.readBackup(doc, readPrefs, readRoster);
        for (String kk : readRoster.keySet())
            assertFalse("no note is left on the dropped hospital: " + kk,
                    kk.startsWith("n_") && kk.length() == 15 && ShiftStore.idOf(kk.charAt(14)) == 4);
        List<int[]> rows = a.shiftsOn(k);
        for (int[] r : rows) assertTrue("no row is left on a hospital the file does not name", r[1] != 4);
        assertEquals("and the kept hospital's row is still there", 1, rows.size());
    }

    /** A work track comes in with its hospital and takes none of the four places. */
    @Test public void aTrackTakesNoPlace() throws Exception {
        SharedPreferences.Editor e = a.sp.edit().clear();
        e.putString("hids", "0,1,2,3,4");
        hosp(e, 0, "A", "1"); hosp(e, 1, "B", "1"); hosp(e, 2, "C", "1"); hosp(e, 3, "D", "1");
        // record 4 is a second track of hospital 0, not a fifth hospital
        hosp(e, 4, "A2", "1");
        e.putInt("hp4", 0).putInt("htu_4", 12);
        for (int i = 0; i < 4; i++) e.putInt("htu_" + i, 12);
        e.commit();
        a.hidsC = null;

        JSONObject doc = new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication())).getJSONObject("data");
        a.applyBackup(doc);
        assertEquals("four hospitals and their track all come in", "0,1,2,3,4", a.sp.getString("hids", ""));
    }
}
