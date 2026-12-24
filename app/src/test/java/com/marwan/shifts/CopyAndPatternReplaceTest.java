package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;

/**
 * Copy and pattern both replace, at the stored day (reviewer H4).
 *
 * The rule itself is checked in FillDayRuleTest; this drives the two buttons that use it, because both faults the
 * review found were in the call sites: the copy kept an N beside the D it brought, and the pattern kept an Off day
 * beside the new shift whenever the hospital's id was not 0.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CopyAndPatternReplaceTest {

    static MainActivity app(String hids) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", hids).putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        return a;
    }

    static String dayKey(MainActivity a, int offset) {
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, offset);
        return a.key(d);
    }

    @Test public void copyReplacesTheShiftAtThatHospital() {
        MainActivity a = app("0");
        String from = dayKey(a, 0), to = dayKey(a, 1);
        a.saveShifts(from, new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));   // a day shift to copy
        a.saveShifts(to, new ArrayList<>(Arrays.asList(new int[]{1, 0, 0, -1})));     // a night already there
        List<String[]> pairs = new ArrayList<>();
        pairs.add(new String[]{from, to});
        HashSet<Integer> hosp = new HashSet<>();
        hosp.add(0);
        a.ex.applyCopy(pairs, hosp, "نسخ");
        List<int[]> after = a.shiftsOn(to);
        assertEquals("the day holds one shift, not two", 1, after.size());
        assertEquals("and it is the one the copy brought", 0, after.get(0)[0]);
    }

    @Test public void thePatternDropsTheOffDayBesideIt() {
        MainActivity a = app("0,1");
        String k = dayKey(a, 0);
        a.saveShifts(k, new ArrayList<>(Arrays.asList(new int[]{3, 0, 0, -1})));     // an Off day
        int[] kinds = new int[7], hosps = new int[7];
        for (int i = 0; i < 7; i++) { kinds[i] = 0; hosps[i] = 1; }                  // a day shift at hospital 1
        Calendar start = (Calendar) a.today().clone();
        a.qk.applyPattern(kinds, hosps, 1, start);
        List<int[]> after = a.shiftsOn(k);
        for (int[] x : after) assertFalse("no Off is left beside the new shift", ShiftStore.off(x[0]));
        boolean shift = false;
        for (int[] x : after) if (x[0] == 0 && x[1] == 1) shift = true;
        assertTrue("and the pattern's own shift is there: " + after.size(), shift);
    }
}
