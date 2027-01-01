package com.marwan.shifts;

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

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The round trip his request turns on (22 Dec): back up one roster, restore it onto a phone that holds three
 * hospitals, and every hospital outside that roster comes out exactly as it went in - name, unit, price, target,
 * colour and photo - with the other roster's shifts still on their days.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BackupScopeRestoreTest {

    private static final String TARGET = "2026-01-05";
    private static final String MONTH = "2026-01";

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1,2")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hr0", 1).putInt("hc0", 3)
                .putString("hs_0_" + TARGET, "1/1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hr1", 2).putInt("hc1", 5)
                .putString("hs_1_" + TARGET, "1/1")
                .putString("h2", "الرحمة").putInt("htu_2", 12).putInt("hr2", 1)
                .putInt("travelgap", 45).putInt("leadMin", 720)
                .commit();
        a.hidsC = null;
        // a shift at a hospital of each roster, on the same day
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        l = a.shiftsOn(k);
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
        // a photo for the hospital outside the roster this test backs up
        try {
            java.io.File f = RosterPhoto.file(RuntimeEnvironment.getApplication(), 1, MONTH);
            f.getParentFile().mkdirs();
            java.io.FileOutputStream o = new java.io.FileOutputStream(f);
            o.write(new byte[]{(byte) 0xFF, (byte) 0xD8, 1, 2, 3});
            o.close();
        } catch (Exception ignored) { }
    }

    private JSONObject fileOf(BackupScope scope) throws Exception {
        JSONObject doc = new JSONObject(ExportLayer.backupJson(RuntimeEnvironment.getApplication(), scope));
        return doc.getJSONObject("data");
    }

    /**
     * A file that carries the shifts and not the settings says nothing about the targets, so it must not re-read the
     * ones on the phone as if they were counts of shifts. The phone here keeps its targets in hours and says so with
     * ht_hours; the migration that turns old shift-counts into hours ran anyway, because it asked the file and the
     * file was silent, and a 24-hour target became 288.
     */
    @Test public void aShiftsOnlyFileLeavesTheHourTargetsAlone() throws Exception {
        a.sp.edit().putBoolean("ht_hours", true).putInt("htl_0", 24).putInt("htl_1", 160).commit();
        JSONObject data = fileOf(new BackupScope(true, 1, false));   // the shifts, and no settings
        a.applyBackup(data);
        assertEquals("a 24-hour target is still 24", 24, a.sp.getInt("htl_0", 0));
        assertEquals("and 160 is still 160", 160, a.sp.getInt("htl_1", 0));
    }

    @Test public void theOtherRostersHospitalsComeOutExactlyAsTheyWentIn() throws Exception {
        JSONObject data = fileOf(new BackupScope(false, 1, true));
        // the phone moves on after the file was taken: the other roster's hospital is renamed, re-united, recoloured
        // and re-targeted, and this roster's own hospital is renamed too, so both sides of the merge are visible
        a.sp.edit().putString("h1", "الجوي الجديد").putInt("htu_1", 24).putInt("hc1", 9)
                .putString("hs_1_" + TARGET, "3/1").putString("h0", "اسم قديم").commit();
        a.applyBackup(data);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the other roster's hospital keeps its name", "الجوي الجديد", a.sp.getString("h1", ""));
        assertEquals("and its unit", 24, a.sp.getInt("htu_1", 0));
        assertEquals("and its colour", 9, a.sp.getInt("hc1", 0));
        assertEquals("and its target", "3/1", a.sp.getString("hs_1_" + TARGET, ""));
        assertTrue("and its photo", RosterPhoto.file(RuntimeEnvironment.getApplication(), 1, MONTH).exists());
        assertEquals("this roster's hospital comes back as the file has it", "النور", a.sp.getString("h0", ""));
        assertTrue("the third hospital is still here", a.sp.contains("h2"));
        assertEquals("and the phone still lists all three", "0,1,2", a.sp.getString("hids", ""));
    }

    @Test public void theOtherRostersShiftStaysOnItsDay() throws Exception {
        JSONObject data = fileOf(new BackupScope(false, 1, true));
        String k = a.key(a.today());
        assertEquals("the file carries one shift, the one at this roster's hospital", 1,
                ShiftStore.parseAll(data.getJSONObject("d_" + k).getString("v")).size());
        a.applyBackup(data);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        // the stored day, not the screen: the calendar shows one roster at a time, so the other roster's row is
        // invisible there by design and a test that read the screen would call a kept shift a lost one
        List<int[]> rows = ShiftStore.parseAll(String.valueOf(a.db().exportAll().get("d_" + k)));
        boolean other = false, mine = false;
        for (int[] r : rows) { if (r[1] == 0) mine = true; if (r[1] == 1) other = true; }
        assertEquals("both shifts are on the day after the restore", 2, rows.size());
        assertTrue("this roster's shift", mine);
        assertTrue("and the other roster's shift is untouched", other);
    }

    @Test public void aScopedFileIsNotRefusedByTheFloorForCarryingFewDays() throws Exception {
        // ten days on the phone, and a one-roster file that carries a single one of them
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            a.saveShifts(a.key(c), new java.util.ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, 0, -1})), false);
            c.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        JSONObject data = fileOf(new BackupScope(false, 1, true));
        a.applyBackup(data);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        int days = 0;
        c = (java.util.Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) { if (!a.shiftsOn(a.key(c)).isEmpty()) days++; c.add(java.util.Calendar.DAY_OF_MONTH, 1); }
        assertEquals("a file that carries part of the app is not a file that lost the month", 10, days);
    }

    @Test public void thePreviewIsBuiltFromTheFileAndNamesBothSides() throws Exception {
        JSONObject data = fileOf(new BackupScope(false, 1, true));
        List<String> prev = a.restorePreview(data);
        StringBuilder all = new StringBuilder();
        for (String s : prev) all.append(s).append("\n");
        assertTrue("it says which roster the file carries", all.toString().contains("روستر"));
        assertTrue("it names the hospitals the file brings", all.toString().contains("النور"));
        assertTrue("and the other one on this roster", all.toString().contains("الرحمة"));
        assertFalse("and it does not pretend to carry the other roster's", all.toString().contains("الجوي"));
    }
}
