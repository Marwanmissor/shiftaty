package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * D5: the ids in a backup file are the numbering of the phone it came from. A partial restore merges by id, so a file
 * that names hospital 0 differently from this phone would rename this phone's hospital - and, because a record is one
 * thing for every roster, it would rename it in a roster the file never spoke about, moving that roster's shifts onto
 * a stranger. It is refused instead, and nothing is written.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RestoreNameClashTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // hospital 0 sits in both rosters, hospital 1 only in the first
        a.sp.edit().clear()
                .putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putString("hrs0", "1,2").putString("hrs1", "1")
                .putInt("roster", 1).commit();
        a.hidsC = null;
    }

    @After public void real() { TestClock.real(); Sync.OFF = false; }

    private JSONObject fileOfRosterOne() throws Exception {
        JSONObject doc = new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication(),
                new BackupScope(false, 1, true)));
        return doc.getJSONObject("data");
    }

    @Test public void aFileThatNamesAnotherHospitalOnASharedRecordIsRefused() throws Exception {
        JSONObject data = fileOfRosterOne();
        // after the file was taken he renamed the shared record on this phone
        a.sp.edit().putString("h0", "مستشفى ج").commit();
        a.applyBackup(data);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the shared record keeps the name this phone gave it", "مستشفى ج", a.sp.getString("h0", ""));
        assertEquals("and the other hospital is untouched", "مستشفى ب", a.sp.getString("h1", ""));
        assertTrue("nothing was renamed into a roster the file never spoke about",
                !"مستشفى أ".equals(a.sp.getString("h0", "")));
    }

    /** A hospital the file's own roster holds on its own is still restored by name: that is what a scoped file is for. */
    @Test public void aHospitalOfTheFilesOwnRosterComesBackAsTheFileHasIt() throws Exception {
        JSONObject data = fileOfRosterOne();
        a.sp.edit().putString("h1", "اسم قديم").commit();
        a.applyBackup(data);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the file's own hospital comes back", "مستشفى ب", a.sp.getString("h1", ""));
    }
}
