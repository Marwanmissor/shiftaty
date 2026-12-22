package com.marwan.shifts;

import android.content.Context;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * What a backup file carries (his request, 22 Dec). A file for one roster holds that roster's shifts and its
 * hospitals and nothing else, a shifts-only file holds no settings, and a file that carries less than everything says
 * so in its own header - inside the data, where the restore actually reads.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BackupScopeTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1,2")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hr0", 1)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hr1", 2)
                .putString("h2", "الرحمة").putInt("htu_2", 12).putInt("hr2", 1)
                .putInt("travelgap", 45).putInt("leadMin", 720)
                .commit();
        a.hidsC = null;
        // one day carrying a shift at a hospital of roster 1 and one of roster 2
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        l = a.shiftsOn(k);
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
    }

    private JSONObject file(BackupScope scope) throws Exception {
        return new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication(), scope));
    }

    @Test public void aFullFileStaysVersionTwoAndSaysNothingAboutScope() throws Exception {
        JSONObject o = file(BackupScope.all());
        assertEquals(2, o.getInt("v"));
        assertFalse("a whole file needs no manifest", o.getJSONObject("data").has("_scope"));
    }

    @Test public void aScopedFileIsVersionThreeAndCarriesItsManifestInsideTheData() throws Exception {
        JSONObject o = file(new BackupScope(false, 1, false));
        assertEquals(3, o.getInt("v"));
        assertTrue("the manifest is inside the data, where the restore reads", o.getJSONObject("data").has("_scope"));
        BackupScope back = BackupScope.from(new JSONObject(
                o.getJSONObject("data").getJSONObject("_scope").getString("v")));
        assertEquals("one roster", 1, back.roster);
        assertFalse("and it is not every roster", back.allRosters);
        assertFalse("nor does it carry settings", back.settings);
    }

    @Test public void aFileForOneRosterCarriesOnlyThatRostersShifts() throws Exception {
        JSONObject data = file(new BackupScope(false, 1, true)).getJSONObject("data");
        String day = data.getJSONObject("d_" + a.key(a.today())).getString("v");
        List<int[]> kept = ShiftStore.parseAll(day);
        assertEquals("one shift, the one at this roster's hospital", 1, kept.size());
        assertEquals("and it is hospital 0", 0, kept.get(0)[1]);
    }

    @Test public void aFileForOneRosterCarriesOnlyThatRostersHospitals() throws Exception {
        JSONObject data = file(new BackupScope(false, 1, true)).getJSONObject("data");
        assertTrue("this roster's hospital is in", data.has("h0"));
        assertTrue("and so is the other one on this roster", data.has("h2"));
        assertFalse("the other roster's hospital is not", data.has("h1"));
        assertEquals("and the roster list names only what it carries", "0,2", data.getJSONObject("hids").getString("v"));
    }

    @Test public void aShiftsOnlyFileCarriesNoSettingsButStillCarriesTheHospitals() throws Exception {
        JSONObject data = file(new BackupScope(true, 1, false)).getJSONObject("data");
        assertFalse("the alert lead is a setting and is not in it", data.has("leadMin"));
        assertFalse("nor is the travel gap", data.has("travelgap"));
        assertTrue("but the hospitals are, or a shift would have no place", data.has("h0") && data.has("hids"));
    }

    @Test public void theWholeFileStillCarriesEverything() throws Exception {
        JSONObject data = file(BackupScope.all()).getJSONObject("data");
        assertTrue("settings", data.has("leadMin") && data.has("travelgap"));
        assertTrue("hospitals", data.has("h0") && data.has("h1") && data.has("h2"));
        assertNotNull(data.getJSONObject("d_" + a.key(a.today())));
    }
}
