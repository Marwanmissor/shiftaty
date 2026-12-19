package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

/**
 * The nine defects an outside review found in the shift arithmetic and the day boundaries, each pinned here. Every
 * one of these was real at HEAD before the fix: the assertions are written to fail against the old code.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class GeminiFixesTest {

    static MainActivity hospital() {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htu_1", 12).commit();
        return a;
    }

    /** Shifts live in the roster database, not in preferences: this writes the day the way the app reads it. */
    static void day(MainActivity a, String key, int[]... shifts) {
        a.db().putRaw("d_" + key, ShiftStore.encode(Arrays.asList(shifts)));
    }

    /** Two shifts that overlap each other yesterday are yesterday's business: they must not flag today. */
    @Test public void twoOverlappingShiftsYesterdayDoNotFlagToday() {
        MainActivity a = hospital();
        // 2026-12-09: D at hospital 0 (08:00-20:00) and A at hospital 1 (08:00-14:00), which overlap each other
        day(a, "2026-12-09", new int[]{0, 0, 0, 0}, new int[]{1, 1, 0, 0});
        assertFalse("today has nothing on it, so there is no clash to report", a.clashOn("2026-12-10"));
    }

    /** A night marked absent occupies no time: it cannot clash with the next morning's shift. */
    @Test public void aNightMarkedAbsentDoesNotClashWithTheMorning() {
        MainActivity a = hospital();
        day(a, "2026-12-09", new int[]{2, 0, ShiftStore.ST_ABSENT, 0});   // N marked absent
        day(a, "2026-12-10", new int[]{0, 0, 0, 0});                      // D the next day
        assertFalse("a night he did not work cannot clash with the morning", a.clashOn("2026-12-10"));
    }

    /** And a night he did work still clashes, so the fix does not simply switch the check off. */
    @Test public void aNightHeWorkedStillClashes() {
        MainActivity a = hospital();
        int night = 1, was = ShiftTimes.HOURS[night];
        try {
            ShiftTimes.HOURS[night] = 14;       // the night runs to 10:00 the next morning
            day(a, "2026-12-09", new int[]{night, 0, 0, 0});
            day(a, "2026-12-10", new int[]{0, 0, 0, 0});
            assertTrue("a real night into a real morning is a clash", a.clashOn("2026-12-10"));
        } finally {
            ShiftTimes.HOURS[night] = was;
        }
    }

    /** The rest gap is measured from the last shift he actually worked. */
    @Test public void theRestGapSkipsANightHeDidNotWork() {
        int[] absentNight = {2, 0, ShiftStore.ST_ABSENT, 0};
        int[] dayShift = {0, 0, 0, 0};
        assertEquals("an absent night is not a night: no rest gap to measure",
                -1, ShiftStore.restGapMin(Collections.singletonList(absentNight), Collections.singletonList(dayShift)));
        assertTrue("a night he worked leaves a real gap",
                ShiftStore.restGapMin(Collections.singletonList(new int[]{2, 0, 0, 0}), Collections.singletonList(dayShift)) >= 0);
    }

    /** A shift that ends at half past midnight is a night shift: the end is compared in minutes. */
    @Test public void aShiftEndingHalfPastMidnightIsANight() {
        int k = 5;                       // a timed kind whose end this test sets
        int was = ShiftStore.END_MIN[k];
        try {
            ShiftStore.END_MIN[k] = 1470;   // 00:30 the next day
            assertTrue("00:30 crosses midnight", ShiftStore.nightType(k));
            ShiftStore.END_MIN[k] = 1440;   // exactly midnight, not past it
            assertFalse("midnight itself is not past midnight", ShiftStore.nightType(k));
        } finally {
            ShiftStore.END_MIN[k] = was;
        }
    }

    /** The figure and its word come from the same rounded count: 23 hours at a 24-hour hospital is «١ شيفت». */
    @Test public void aCountThatRoundsToWholeTakesTheOnesWord() {
        assertEquals("the word agrees with the figure that is printed", 1, DataLayer.unitWord(23.0 / 24));
        assertEquals("and a genuine half is still a fraction", 11, DataLayer.unitWord(0.5));
    }

    /** A figure that rounds to a whole one prints whole: 1.96 is 2, never 2.0. */
    @Test public void aFigureThatRoundsToWholePrintsWhole() {
        assertEquals("2", DataLayer.num(1.96));
        assertEquals("2", DataLayer.num(2.04));
        assertEquals("1.5", DataLayer.num(1.5));
    }

    /** Changing the hospital's unit carries its second track's weekly limit with it. */
    @Test public void changingTheUnitCarriesTheSecondTracksLimit() {
        MainActivity a = hospital();
        a.sp.edit().putString("hids", "0,1").putInt("hp1", 0)   // record 1 is hospital 0's second track
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putInt("wlh_0", 60).putInt("wlh_1", 60).commit();
        a.hidsC = null;
        a.setUnit(0, 24);
        assertEquals("the hospital's own limit keeps its count", 5, a.weekLimitShifts(0), 1e-9);
        assertEquals("and so does the second track's", 5, a.weekLimitShifts(1), 1e-9);
    }
}
