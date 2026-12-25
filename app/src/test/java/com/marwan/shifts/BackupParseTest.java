package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The three things a restore must never lose quietly, which Gemini's second item claims it does: a hospital whose id
 * is a letter rather than a digit, a hospital shared by two rosters, and the hours and notes that hang off a day.
 *
 * The claim, as it came: "a partial backup misparses letter ids, ignores the shared roster's hours and drops the hours
 * and notes keys". Each is checked here against the code as it stands, from a file written by the app itself.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BackupParseTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1,a")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hr0", 1)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hr1", 2)
                // the eleventh hospital: its id in the list is the character "a", its settings keys carry the number 10
                .putString("h10", "الرحمة").putInt("htu_10", 24).putString("hrs10", "1,2").putInt("hr10", 1)
                .commit();
        a.hidsC = null;
    }

    static JSONObject data(BackupScope scope) throws Exception {
        return new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication(), scope)).getJSONObject("data");
    }

    /** A hospital whose id is a letter is still a hospital the file has to carry, and the restore has to keep. */
    @Test public void aLetterIdSurvivesTheRoundTrip() throws Exception {
        JSONObject d = data(new BackupScope(false, 1, true));
        StringBuilder keys = new StringBuilder();
        for (java.util.Iterator<String> it = d.keys(); it.hasNext(); ) keys.append(it.next()).append(' ');

        assertTrue("the file lists the eleventh hospital", d.getJSONObject("hids").getString("v").contains("a"));
        assertTrue("and its name", d.has("h10"));
        assertEquals("and its unit", 24, d.getJSONObject("htu_10").getInt("v"));

        a.sp.edit().putString("h10", "اسم قديم").putInt("htu_10", 12).commit();
        a.applyBackup(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the restore brings the letter-id hospital back by name", "الرحمة", a.sp.getString("h10", ""));
        assertEquals("and by unit", 24, a.sp.getInt("htu_10", 0));
        assertTrue("and it is still in the phone's list", a.sp.getString("hids", "").contains("a"));
    }

    /**
     * A hospital that sits in two rosters is in the file of both of them. The file of roster 2 must carry the hospital
     * whose first roster is 1, with its unit and its shifts.
     */
    @Test public void aSharedHospitalIsInTheFileOfEitherRoster() throws Exception {
        String k = a.key(a.today());
        java.util.List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 10);          // a shift at the eleventh hospital, which sits in rosters 1 and 2
        a.saveShifts(k, l);

        JSONObject d = data(new BackupScope(false, 2, true));
        assertTrue("the file of roster 2 carries the shared hospital", d.has("h10"));
        assertEquals("with its unit", 24, d.getJSONObject("htu_10").getInt("v"));
        assertTrue("and its shift on the day", d.has("d_" + k));
        assertEquals("one shift in it", 1, ShiftStore.parseAll(d.getJSONObject("d_" + k).getString("v")).size());
    }

    /** The hours recorded for a hospital on a day, and the note written on it, both come back from a restore. */
    @Test public void hoursAndNotesComeBack() throws Exception {
        String day = a.key(a.today());
        a.sp.edit().putInt("ht_0_" + day, 480).commit();
        a.db().setNote(day, 0, 0, "ملاحظة اليوم");

        JSONObject d = data(BackupScope.all());
        assertEquals("the file carries the hours recorded on the day", 480,
                d.getJSONObject("ht_0_" + day).getInt("v"));
        String noteKey = null;
        for (java.util.Iterator<String> it = d.keys(); it.hasNext(); ) {
            String key = it.next();
            if (key.startsWith("n_") && key.endsWith(ShiftStore.idChar(0) + "")) noteKey = key;
        }
        assertNotNull("and the note", noteKey);

        // the phone moves on: the hours and the note are cleared, then the file is put back
        a.sp.edit().remove("ht_0_" + day).commit();
        a.db().setNote(day, 0, 0, null);
        a.applyBackup(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the hours are back", 480, a.sp.getInt("ht_0_" + day, 0));
        assertEquals("and the note is back", "ملاحظة اليوم", a.db().getNote("d", day, 0, 0));
    }
}
