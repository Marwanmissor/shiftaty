package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * A year's leave balance is days, not a month's shifts. It went through the month target's parse, whose ceiling is
 * fifty, so a nurse with sixty days was refused her own number and told it was not a count (the second review).
 */
public class LeaveDaysCeilingTest {

    @Test public void aBalanceAboveFiftyIsADayCountNotATarget() {
        TargetCount days = TargetCount.parse("60", 365);
        assertNotNull("sixty days is a real balance", days);
        assertEquals("and it is sixty", 60.0, days.value(), 0.0001);
        assertEquals("ninety too", 90.0, TargetCount.parse("٩٠", 365).value(), 0.0001);
        assertNull("a year is the ceiling", TargetCount.parse("366", 365));
        assertNull("and zero is still not a count", TargetCount.parse("0", 365));
    }

    @Test public void theMonthTargetKeepsItsOwnCeiling() {
        assertNull("a month cannot hold sixty shifts", TargetCount.parse("60"));
        assertEquals("and fifty is still the most", 50.0, TargetCount.parse("50").value(), 0.0001);
    }
}
