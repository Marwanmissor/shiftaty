package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Copying last month onto this one writes the shifts it brings and nothing else. It used to write the kept list over
 * the whole destination day, so a shift at a hospital he did not tick was deleted with its note, and the answers he
 * had already marked were zeroed - today is not locked, so that was one tap away.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CopyPrevSafetyTest {

    private MainActivity a;

    private MainActivity fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Beta1CountingTest.install("0");
        a.sp.edit().putString("hids", "0,1").putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
        return a;
    }

    private String key(int offset) {
        Calendar c = (Calendar) a.today().clone();
        c.add(Calendar.DAY_OF_MONTH, offset);
        return a.key(c);
    }

    @Test public void aShiftAtAHospitalHeDidNotTickStaysWithItsNote() {
        MainActivity a = fresh();
        String src = key(-1), dst = key(0);
        a.saveShifts(src, new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})), false);
        a.saveShifts(dst, new ArrayList<>(Arrays.asList(new int[]{1, 1, 0, -1})), false);
        a.setNote(dst, new int[]{1, 1, 0, -1}, "ملاحظة");
        List<String[]> pairs = new ArrayList<>();
        pairs.add(new String[]{src, dst});
        a.ex.applyCopy(pairs, new HashSet<>(Arrays.asList(0)), "");
        List<int[]> after = a.shiftsOn(dst);
        assertEquals("the copied shift and the one that was already there", 2, after.size());
        assertEquals("the note on the untouched shift is still there", "ملاحظة", a.note(dst, new int[]{1, 1, 0, -1}));
    }

    @Test public void anAnsweredShiftOnTheDestinationIsNotZeroed() {
        MainActivity a = fresh();
        String src = key(-1), dst = key(0);
        a.saveShifts(src, new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})), false);
        a.saveShifts(dst, new ArrayList<>(Arrays.asList(new int[]{0, 0, ShiftStore.ST_EARLY, -1})), false);
        List<String[]> pairs = new ArrayList<>();
        pairs.add(new String[]{src, dst});
        a.ex.applyCopy(pairs, new HashSet<>(Arrays.asList(0)), "");
        List<int[]> after = a.shiftsOn(dst);
        assertEquals("one shift that day", 1, after.size());
        assertEquals("the answer he marked is still there", ShiftStore.ST_EARLY, after.get(0)[2]);
    }
}
