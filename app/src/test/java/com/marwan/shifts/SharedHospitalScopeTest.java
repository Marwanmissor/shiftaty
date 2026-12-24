package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A hospital that is in two rosters is inside a backup of either one (the beta4 work order, item 6).
 *
 * A scope is a roster. The four places that filtered a partial backup read the hospital's single «hr» entry, which
 * remembers only the first roster it was written into, and ignored the list: a hospital shared by rosters 1 and 2
 * was left out of a backup of roster 2 with its shifts, its note and its photo.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SharedHospitalScopeTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // hospital 0 is in rosters 1 and 2, and its «hr» still points at the first of them
        a.sp.edit().clear()
                .putString("hids", "0,1")
                .putString("h0", "مستشفى مشترك").putInt("htu_0", 12).putInt("hr0", 1).putString("hrs0", "1,2")
                .putString("h1", "مستشفى تاني").putInt("htu_1", 12).putInt("hr1", 1).putString("hrs1", "1")
                .commit();
        a.hidsC = null;
        String k = a.key(a.today());
        List<int[]> l = new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1}));
        a.saveShifts(k, l);
        a.setNote(k, new int[]{0, 0, 0, -1}, "ملاحظة المستشفى المشترك");
    }

    private JSONObject file(int roster) throws Exception {
        return new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication(),
                new BackupScope(false, roster, true)));
    }

    @Test public void theSharedHospitalsShiftIsInABackupOfEitherRoster() throws Exception {
        String k = a.key(a.today());
        for (int roster : new int[]{1, 2}) {
            JSONObject o = file(roster);
            String day = o.getJSONObject("data").optJSONObject("d_" + k) == null ? ""
                    : o.getJSONObject("data").getJSONObject("d_" + k).getString("v");
            assertTrue("roster " + roster + " carries the shared hospital's shift: " + day,
                    ShiftStore.parseAll(day).size() == 1);
        }
    }

    @Test public void theSharedHospitalsNoteIsInABackupOfEitherRoster() throws Exception {
        String k = a.key(a.today());
        for (int roster : new int[]{1, 2}) {
            JSONObject data = file(roster).getJSONObject("data");
            assertTrue("roster " + roster + " carries the note: " + data.keys(),
                    data.has("n_" + k + "_0" + ShiftStore.idChar(0)));
        }
    }

    @Test public void aHospitalOutsideTheScopeIsStillLeftOut() throws Exception {
        // hospital 1 is only in roster 1, so a backup of roster 2 must not carry it
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 1);
        a.saveShifts(k, l);
        JSONObject data = file(2).getJSONObject("data");
        String day = data.optJSONObject("d_" + k) == null ? "" : data.getJSONObject("d_" + k).getString("v");
        boolean carriesTheOther = false;
        for (int[] s : ShiftStore.parseAll(day)) if (s[1] == 1) carriesTheOther = true;
        assertFalse("roster 2 does not carry a hospital that is only in roster 1", carriesTheOther);
    }
}
