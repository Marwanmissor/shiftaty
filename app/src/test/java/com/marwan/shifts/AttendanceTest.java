package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * The counting contract's acceptance examples, on the class every screen reads: attendance is attended over the
 * roster, coverage compares the roster with the target, and neither is a count of what is left.
 */
public class AttendanceTest {
    // The exception to the suite's still date: this class counts attendance against the real clock on purpose, so it clears the pin the suite starts
    // with and holds that it is really clear.
    @org.junit.Before public void realClockPlease() { TestClock.real(); TestClock.assertRealClock(); }

    @Test public void sevenOfTwentyOneWithTargetSeventeen() {
        Attendance a = new Attendance(7, 21, TargetCount.of(17, 1));
        assertEquals(33, a.percent());
        assertEquals(1, a.coverage());
        assertEquals(4, a.gap(), 0);
    }

    @Test public void twelveOfFifteenIsShortByTwoInTheRoster() {
        Attendance a = new Attendance(12, 15, TargetCount.of(17, 1));
        assertEquals(80, a.percent());
        assertEquals(-1, a.coverage());
        assertEquals(2, a.gap(), 0);
    }

    @Test public void aRosterOfSeventeenCoversATargetOfSeventeen() {
        assertEquals(0, new Attendance(3, 17, TargetCount.of(17, 1)).coverage());
    }

    /** The week: 5 rostered, 1 attended, 1 leave, 3 ahead. The denominator is the whole roster, never 1/2. */
    @Test public void theWeekReadsOneOfFive() {
        assertEquals(20, new Attendance(1, 5, TargetCount.NONE).percent());
    }

    @Test public void anEmptyRosterHasNoPercentAndNoDivision() {
        Attendance a = new Attendance(0, 0, TargetCount.of(17, 1));
        assertFalse(a.hasRoster());
        assertEquals(0, a.percent());
        assertEquals(-1, a.coverage());
    }

    /** At unit 18 two X shifts are 8/3 units; a target of 8/3 typed as a fraction is met exactly, not by rounding. */
    @Test public void thirdsCompareExactlyEnough() {
        double roster = 24.0 / 18 + 24.0 / 18;
        assertEquals(0, new Attendance(0, roster, TargetCount.of(8, 3)).coverage());
    }

    /** Attendance only grows with attended shifts: the target plays no part in the percentage. */
    @Test public void theTargetNeverMovesThePercentage() {
        assertEquals(new Attendance(7, 21, TargetCount.NONE).percent(),
                new Attendance(7, 21, TargetCount.of(40, 1)).percent());
    }
}
