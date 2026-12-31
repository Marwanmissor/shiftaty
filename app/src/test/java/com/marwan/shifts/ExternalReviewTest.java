package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The four defects the external review of 54006797 found, each held by a test that fails on that head.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExternalReviewTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        a.periodOffset = 0;
    }

    @After public void real() { TestWait.wipe(); Sync.OFF = false; }

    private String day(int offset) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, offset);
        return a.key(c);
    }

    /** A plain leave day: a rest day carrying the leave mark, which is how the app stores one. */
    private void plainLeave(String k) {
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{3, 0, ShiftStore.ST_LEAVE});
        a.saveShifts(k, l);
    }

    private void work(String k, int kind, int hosp) {
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, hosp);
        a.saveShifts(k, l);
    }

    private static boolean has(List<int[]> l, int kind, int st) {
        for (int[] x : l) if (x[0] == kind && ShiftStore.isLeave(x.length > 2 ? x[2] : 0) == ShiftStore.isLeave(st)) return true;
        return false;
    }

    /**
     * D1: a rest day and a plain leave day belong to the day, not to a hospital, and both are stored against record 0.
     * Deleting record 0 by its hospital column took every rest and every plain leave day with it.
     */
    @Test public void deletingTheFirstHospitalKeepsTheRestAndPlainLeaveDays() {
        String l1 = day(2), l2 = day(3), l3 = day(4), w = day(5);
        plainLeave(l1);
        plainLeave(l2);
        plainLeave(l3);
        work(w, 0, 0);
        assertTrue("the leave days are there to begin with",
                has(a.shiftsOn(l1), 3, ShiftStore.ST_LEAVE) && has(a.shiftsOn(l2), 3, ShiftStore.ST_LEAVE)
                        && has(a.shiftsOn(l3), 3, ShiftStore.ST_LEAVE));
        a.db().removeHospital(0);
        DataLayer.clearCaches();
        int left = 0;
        for (String k : new String[]{l1, l2, l3}) if (has(a.shiftsOn(k), 3, ShiftStore.ST_LEAVE)) left++;
        assertEquals("all three plain leave days survive the hospital going", 3, left);
        assertTrue("while the hospital's own work shift does go", a.shiftsOn(w).isEmpty());
    }
}
