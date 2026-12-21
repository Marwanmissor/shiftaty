package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The supervisor roster is gone from the app, but a file written by a build that had it must still restore: it
 * brings the roster back and carries nothing for the team, instead of failing the whole restore on a key the app no
 * longer knows.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class OldTeamBackupTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void aFileThatCarriesTheOldTeamStillRestores() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        JSONObject doc = new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication())).getJSONObject("data");
        // a file from a build that still had the supervisor roster
        JSONObject team = new JSONObject();
        team.put("name", "الإشراف");
        team.put("staff", new org.json.JSONArray().put("سارة"));
        doc.put("team", team);
        doc.put("teamInBackup", true);
        a.applyBackup(doc);
        assertEquals("the roster in the file comes back", "0", a.sp.getString("hids", ""));
        assertEquals("and its hospital keeps its unit", 12, a.sp.getInt("htu_0", 0));
        assertTrue("the old team switch is not carried as a setting", !a.sp.contains("teamInBackup"));
        assertNotNull("and the app is running", a.getWindow().getDecorView());
    }
}
