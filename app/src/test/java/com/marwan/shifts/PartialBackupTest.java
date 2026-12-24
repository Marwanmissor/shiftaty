package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;

/**
 * A file of one roster carries that roster and nothing else (the third review, item 2).
 *
 * Three ways it did not: the hospital list was cut with parseInt on one-character ids, so every hospital from the
 * tenth up (a letter, not a digit) was kept whatever roster it was in; a hospital's roster was read from hr alone,
 * so a hospital that also sits in the roster being saved was dropped; and hrs and tn were not counted as a
 * hospital's own keys at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PartialBackupTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1,2,3,4,5,6,7,8,9,a,b").commit();
        a.hidsC = null;
        SharedPreferences.Editor e = a.sp.edit();
        // roster 1 holds 0..9; roster 2 holds a (record 10) and b (record 11)
        for (int h = 0; h <= 9; h++) DataLayer.setRosters(e, h, Arrays.asList(1));
        DataLayer.setRosters(e, 10, Arrays.asList(2));
        DataLayer.setRosters(e, 11, Arrays.asList(1, 2));   // shared: in both rosters
        e.commit();
        a.hidsC = null;
        return a;
    }

    private static JSONObject prefsOf(MainActivity a, int roster) throws Exception {
        BackupScope scope = new BackupScope(false, roster, true);
        return new JSONObject(ExportLayer.backupJson(a, scope)).getJSONObject("data");
    }

    @Test public void aLetterIdHospitalFollowsItsRoster() throws Exception {
        MainActivity a = app();
        JSONObject one = prefsOf(a, 1);
        String hids = one.getJSONObject("hids").getString("v");
        assertTrue("roster 1's file names its own hospitals: " + hids, hids.contains("9"));
        assertTrue("and not record 10, which is in roster 2: " + hids, !hids.contains("a"));
        assertTrue("and keeps the shared record 11: " + hids, hids.contains("b"));
        JSONObject two = prefsOf(a, 2);
        String hids2 = two.getJSONObject("hids").getString("v");
        assertTrue("roster 2's file names record 10: " + hids2, hids2.contains("a"));
        assertTrue("and the shared record 11: " + hids2, hids2.contains("b"));
        assertTrue("and not roster 1's hospitals: " + hids2, !hids2.contains("9"));
    }

    @Test public void aSharedHospitalIsInTheFileOfBothRosters() throws Exception {
        MainActivity a = app();
        a.sp.edit().putString("h11", "Shared").putString("hrs11", "1,2").commit();
        assertEquals("record 11 is in both rosters", 2, a.rostersOf(11).size());
        assertTrue("its name is in roster 1's file", prefsOf(a, 1).has("h11"));
        assertTrue("and in roster 2's file", prefsOf(a, 2).has("h11"));
    }

    @Test public void hrsAndTnAreAHospitalsOwnKeys() {
        assertEquals("hrs is a hospital's key", 11, ExportLayer.hospitalKeyId("hrs11"));
        assertEquals("tn is a hospital's key", 11, ExportLayer.hospitalKeyId("tn11"));
        assertEquals("and a letter id is not one", -1, ExportLayer.hospitalKeyId("hrsa"));
    }
}
