package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Laying a pattern over the month writes its own hospital and nothing else. It used to write the whole day, so a
 * shift at another hospital on that day was deleted with its note, and the attendance marked on it went too.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PatternApplySafetyTest {

    private MainActivity a;

    private MainActivity fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Beta1CountingTest.install("0");
        a.sp.edit().putString("hids", "0,1").putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
        return a;
    }

    /** A pattern of one day shift at hospital 0, starting on the first day of the period. */
    private void apply(int kind, int hosp) {
        a.qk.applyPattern(new int[]{kind}, new int[]{hosp}, 1, a.periodStart());
    }

    @Test public void anotherHospitalsShiftOnThatDayStays() {
        MainActivity a = fresh();
        Calendar first = (Calendar) a.periodStart().clone();
        String k = a.key(first);
        a.saveShifts(k, new ArrayList<>(Arrays.asList(new int[]{1, 1, 0, -1})), false);
        a.setNote(k, new int[]{1, 1, 0, -1}, "ملاحظة");
        apply(0, 0);
        List<int[]> after = a.shiftsOn(k);
        boolean other = false;
        for (int[] x : after) if (x[1] == 1 && x[0] == 1) other = true;
        assertEquals("the pattern's own shift is written", true, after.size() >= 1);
        assertEquals("and the other hospital's night is still there", true, other);
        assertEquals("with its note", "ملاحظة", a.note(k, new int[]{1, 1, 0, -1}));
    }

    @Test public void anAnsweredShiftIsNotZeroedByThePattern() {
        MainActivity a = fresh();
        Calendar first = (Calendar) a.periodStart().clone();
        String k = a.key(first);
        a.saveShifts(k, new ArrayList<>(Arrays.asList(new int[]{0, 0, ShiftStore.ST_EARLY, -1})), false);
        apply(0, 0);
        List<int[]> after = a.shiftsOn(k);
        assertEquals("one shift that day", 1, after.size());
        assertEquals("the answer he marked survives the pattern", ShiftStore.ST_EARLY, after.get(0)[2]);
    }

    /** A pattern never writes into a past day that is locked: the days behind him are not the sheet's to fill. */
    @Test public void aLockedPastDayIsNotFilled() {
        MainActivity a = fresh();
        Calendar y = (Calendar) a.today().clone(); y.add(Calendar.DAY_OF_MONTH, -1);
        String past = a.key(y);
        Calendar f = (Calendar) a.today().clone(); f.add(Calendar.DAY_OF_MONTH, 1);
        String future = a.key(f);
        PatternLearn.Result r = new PatternLearn.Result();
        r.fills.put(past, new int[]{0, 0});
        r.fills.put(future, new int[]{0, 0});
        new CalendarScreen(a).fillPattern(r, Sync.monthKey(a.periodStart()));
        assertEquals("yesterday is locked and stays empty", 0, a.shiftsOn(past).size());
        assertEquals("tomorrow takes the shift", 1, a.shiftsOn(future).size());
    }
}
