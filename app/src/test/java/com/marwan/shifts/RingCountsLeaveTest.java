package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * His decision of 27 December, from his own screen: Sednaoui read «حضرت ٩ · إجازة ٣ · باقي ٣ من ١٥» with the ring at
 * 60%. The remaining line already counted the leave, so the ring was the one figure that did not. If leave is not
 * deducted from the target, it counts in this counter as though he attended it: the numerator is attended plus leave,
 * against the target.
 */
public class RingCountsLeaveTest {

    private static Attendance sednaoui() {
        // 9 attended, 3 leave, 15 on the roster, a target of 15
        return new Attendance(9, 15, TargetCount.of(15, 1), 0, 3, 0);
    }

    @Test public void theRingCountsLeaveAsAttended() {
        assertEquals("9 attended and 3 leave of a target of 15 is 80%", 80, sednaoui().percent());
        assertEquals("and three are still left", 3.0, sednaoui().rest(), 1e-9);
    }

    @Test public void withoutATargetItIsAgainstTheRoster() {
        Attendance at = new Attendance(9, 15, TargetCount.NONE, 0, 3, 0);
        assertEquals("the roster is the denominator when no target is set", 80, at.percent());
    }

    @Test public void aMonthOfLeaveReadsFull() {
        assertEquals("every shift taken as leave counts", 100,
                new Attendance(0, 15, TargetCount.of(15, 1), 0, 15, 0).percent());
    }

    @Test public void absenceDoesNotCount() {
        assertEquals("absence is not leave and does not count", 60,
                new Attendance(9, 15, TargetCount.of(15, 1), 0, 0, 3).percent());
    }
}
