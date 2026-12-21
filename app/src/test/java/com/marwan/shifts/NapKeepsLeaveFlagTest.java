package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Muse's finding: the leave make-up flag lives in the fifth slot of a shift, and withNap rebuilt the entry without it,
 * so tapping the nap on a night shift turned a deducted leave into a plain one. Together with the restore bug the
 * flag survived neither a nap change nor a restore, so both are checked here as one story.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NapKeepsLeaveFlagTest {

    @Test public void tappingTheNapKeepsTheLeaveFlag() {
        int[] flagged = {1, 0, 0, -1, ShiftStore.LEAVE_DEDUCTED};
        int[] napped = ShiftStore.withNap(flagged, 1);
        assertEquals("the entry is still a shift with a nap", 1, napped[3]);
        assertTrue("and it kept its fifth slot", napped.length > 4);
        assertEquals("the leave flag is still set", ShiftStore.LEAVE_DEDUCTED, napped[4]);
    }

    @Test public void aShiftWithoutTheFlagGainsNothing() {
        int[] plain = {1, 0, 0, -1};
        int[] napped = ShiftStore.withNap(plain, 0);
        assertEquals("the nap is set", 0, napped[3]);
        assertTrue("and no flag was invented", napped.length == 4);
    }

    /** The story end to end: set the flag, tap the nap, export, restore, and the flag is still there. */
    @Test public void theFlagSurvivesTheNapAndARestore() {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        Calendar d = AbsentPayTest.day(a, 1);
        String k = MainActivity.key(d);
        a.saveShifts(k, new ArrayList<>(java.util.Arrays.asList(new int[][]{{1, 0, 0, -1, ShiftStore.LEAVE_DEDUCTED}})), false);
        // the day sheet's nap tap
        List<int[]> l = a.shiftsOn(k);
        assertEquals("one shift on the day", 1, l.size());
        a.saveShifts(k, new ArrayList<>(java.util.Arrays.asList(new int[][]{ShiftStore.withNap(l.get(0), 1)})), false);
        List<int[]> after = a.shiftsOn(k);
        assertTrue("the nap took", after.get(0)[3] == 1);
        assertEquals("and the flag is still set", ShiftStore.LEAVE_DEDUCTED, after.get(0)[4]);
        // and it travels through a backup
        Map<String, String> backup = a.db().exportAll();
        a.db().replaceAll(new LinkedHashMap<String, String>());
        a.db().replaceAll(backup);
        List<int[]> back = ShiftStore.parseAll(a.db().getDay("d_", k));
        assertEquals("one shift came back", 1, back.size());
        assertEquals("with its nap", 1, back.get(0)[3]);
        assertEquals("and its flag", ShiftStore.LEAVE_DEDUCTED, back.get(0)[4]);
    }
}
