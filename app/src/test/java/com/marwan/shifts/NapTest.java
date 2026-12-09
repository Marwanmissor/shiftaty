package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * التشفت: a three hour window inside a night shift. It lives on the shift's own entry, so the tests are about the
 * day string keeping it, and about it never touching the attendance marks.
 */
public class NapTest {
    static boolean[] act(String csv) { return ShiftStore.activeOf(csv); }

    @Test public void aNapIsWrittenOnItsOwnShiftAndNothingElse() {
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{1, 0, 0, 0});
        l.add(new int[]{0, 1, ShiftStore.ST_EARLY, -1});
        assertEquals("10n0,0101", ShiftStore.encode(l));
    }

    @Test public void aDayWrittenBeforeTheNapStillReadsExactlyAsItDid() {
        List<int[]> r = ShiftStore.parse("10,0101", act("0,1"));
        assertEquals(2, r.size());
        assertEquals(-1, ShiftStore.napOf(r.get(0)));
        assertEquals(-1, ShiftStore.napOf(r.get(1)));
        assertEquals("10,0101", ShiftStore.encode(r));
    }

    @Test public void theNapSurvivesTheDayStringInBothHalves() {
        for (int nap = 0; nap <= 1; nap++) {
            List<int[]> l = new ArrayList<>();
            l.add(new int[]{1, 1, ShiftStore.ST_LATE | ShiftStore.ST_EARLY, nap});
            List<int[]> back = ShiftStore.parse(ShiftStore.encode(l), act("1"));
            assertEquals(1, back.size());
            assertEquals(1, back.get(0)[0]);
            assertEquals(1, back.get(0)[1]);
            assertEquals(ShiftStore.ST_LATE | ShiftStore.ST_EARLY, back.get(0)[2]);
            assertEquals(nap, ShiftStore.napOf(back.get(0)));
        }
    }

    @Test public void onlyTheTwoHalvesOfTheNightAreAccepted() {
        assertEquals(0, ShiftStore.parseNap("10n0"));
        assertEquals(1, ShiftStore.parseNap("10n1"));
        assertEquals(-1, ShiftStore.parseNap("10n2"));
        assertEquals(-1, ShiftStore.parseNap("10"));
        assertEquals(-1, ShiftStore.parseNap("10n"));
        assertEquals(-1, ShiftStore.parseNap(null));
        assertEquals(1, ShiftStore.parseNap("1001n1"));   // after a two digit status too
    }

    @Test public void theWindowIsThreeHoursStartingAtMidnightOrAtThree() {
        assertEquals(1440, ShiftStore.napStartMin(0));
        assertEquals(1620, ShiftStore.napStartMin(1));
        assertEquals(1620, ShiftStore.napEndMin(0));
        assertEquals(1800, ShiftStore.napEndMin(1));
        assertEquals(180, ShiftStore.napEndMin(1) - ShiftStore.napStartMin(1));
    }

    @Test public void aDayShiftHasNoNapAndANightShiftDoes() {
        assertTrue(ShiftStore.napAllowed(1));      // night
        assertFalse(ShiftStore.napAllowed(0));     // day
        assertFalse(ShiftStore.napAllowed(3));     // off
    }

    @Test public void withNapKeepsTheShiftTheHospitalAndTheMarks() {
        int[] s = ShiftStore.withNap(new int[]{1, 2, ShiftStore.ST_LATE}, 1);
        assertEquals(1, s[0]);
        assertEquals(2, s[1]);
        assertEquals(ShiftStore.ST_LATE, s[2]);
        assertEquals(1, ShiftStore.napOf(s));
        int[] off = ShiftStore.withNap(s, -1);     // turning it off leaves everything else as it was
        assertEquals(-1, ShiftStore.napOf(off));
        assertEquals(ShiftStore.ST_LATE, off[2]);
        assertEquals(1, off[0]);
        assertEquals(2, off[1]);
    }

    @Test public void theNapIsNotOneOfTheAttendanceMarks() {
        int[] s = ShiftStore.withNap(new int[]{1, 0, ShiftStore.ST_ABSENT}, 0);
        assertEquals(ShiftStore.ST_ABSENT, s[2]);
        assertTrue(ShiftStore.any(s[2]));
        assertEquals(0, ShiftStore.napOf(s));
        assertEquals(-1, ShiftStore.napOf(null));   // no entry means no nap
        assertEquals(-1, ShiftStore.napOf(new int[]{1, 0, 0}));
    }
}
