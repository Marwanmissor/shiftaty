package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * Filling a day with a copy or a pattern leaves the rest of that day alone.
 *
 * The rule returned out of the loop the moment it met a shift he had already answered, so every entry after it was
 * dropped: a day with an answered shift for one hospital and a shift for another lost the second hospital's shift and
 * its note (Gemini on 03c92bb, 26 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class FillDayKeepsTheDayTest {

    /** A recorded shift: the status bits say he answered it. */
    private static int[] answered(int kind, int hosp) { return new int[]{kind, hosp, 1, -1}; }
    private static int[] plain(int kind, int hosp) { return new int[]{kind, hosp, 0, -1}; }

    @Test public void anotherHospitalsShiftSurvivesACopyOnAnAnsweredDay() {
        List<int[]> day = new ArrayList<>();
        day.add(answered(0, 0));     // hospital 0, answered: the copy must not overwrite it
        day.add(plain(1, 1));        // hospital 1, and its note lives on the same entry
        List<int[]> out = Extras.fillDay(day, 0, 0);
        assertEquals("both hospitals are still on the day: " + show(out), 2, out.size());
        boolean one = false;
        for (int[] x : out) if (x[1] == 1) one = true;
        assertTrue("and the other hospital's shift was not dropped: " + show(out), one);
    }

    @Test public void anAnsweredShiftIsNotOverwritten() {
        List<int[]> day = new ArrayList<>();
        day.add(answered(0, 0));
        List<int[]> out = Extras.fillDay(day, 1, 0);
        assertEquals("one shift on the day", 1, out.size());
        assertEquals("and it is still the one he answered", 0, out.get(0)[0]);
        assertEquals("with its answer", 1, out.get(0)[2]);
    }

    @Test public void aDayWithNoAnswerTakesTheNewShift() {
        List<int[]> day = new ArrayList<>();
        day.add(plain(1, 0));
        List<int[]> out = Extras.fillDay(day, 0, 0);
        assertEquals("the hospital holds one shift a day", 1, out.size());
        assertEquals("and it is the new one", 0, out.get(0)[0]);
    }

    private static String show(List<int[]> l) {
        StringBuilder b = new StringBuilder();
        for (int[] x : l) b.append(java.util.Arrays.toString(x)).append(" ");
        return b.toString();
    }
}
