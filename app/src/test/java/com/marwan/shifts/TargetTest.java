package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * A target is typed in shifts and stored in hours, and the shift it is counted in is that hospital's own unit.
 * One unit is what one shift means there, so the same hours are worth different counts at different hospitals.
 */
public class TargetTest {

    @Test public void hoursAsUnitsAtEachHospitalsOwnLength() {
        assertEquals("a twelve hour hospital: 204 hours is seventeen shifts", 17.0, DataLayer.unitsOf(204, 12), 0.0001);
        assertEquals(15.0, DataLayer.unitsOf(180, 12), 0.0001);
        assertEquals("an eighteen hour hospital: 180 hours is ten shifts", 10.0, DataLayer.unitsOf(180, 18), 0.0001);
        assertEquals(8.0, DataLayer.unitsOf(192, 24), 0.0001);
        assertEquals("a nonsense unit counts nothing rather than guessing twelve", 0.0, DataLayer.unitsOf(204, 0), 0.0001);
    }

    @Test public void aShiftIsWorthItsHoursOverTheHospitalsUnit() {
        assertEquals("an X at twelve", 2.0, DataLayer.unitsOf(24, 12), 0.0001);
        assertEquals("an X at eighteen", 1.33, DataLayer.unitsOf(24, 18), 0.01);
        assertEquals("an X at twenty-four", 1.0, DataLayer.unitsOf(24, 24), 0.0001);
        assertEquals("a six hour kind at twelve", 0.5, DataLayer.unitsOf(6, 12), 0.0001);
        assertEquals("a six hour kind at eighteen", 0.33, DataLayer.unitsOf(6, 18), 0.01);
        assertEquals("a day shift at eighteen", 0.67, DataLayer.unitsOf(12, 18), 0.01);
    }

    /** A count of shifts carries one decimal at most, and a third is rounded rather than truncated. Which digits it uses is pinned in UnitCountTest. */
    @Test public void aFractionIsNeverRoundedToAHalf() {
        assertEquals("1.3", digits(DataLayer.unitNum(DataLayer.unitsOf(24, 18))));
        assertEquals("0.3", digits(DataLayer.unitNum(DataLayer.unitsOf(6, 18))));
        assertEquals("4.5", digits(DataLayer.unitNum(4.5)));
        assertEquals("15", digits(DataLayer.unitNum(15)));
    }

    /** The figure in ASCII digits with its separator as a dot, so the check does not depend on which digits the device prints. */
    private static String digits(String s) {
        StringBuilder b = new StringBuilder();
        boolean dot = false;
        for (char c : s.toCharArray()) {
            if (c >= 0x0660 && c <= 0x0669) { if (dot) { b.append('.'); dot = false; } b.append((char) ('0' + (c - 0x0660))); }
            else if (c >= '0' && c <= '9') { if (dot) { b.append('.'); dot = false; } b.append(c); }
            else if (c == '.' || !Character.isDigit(c)) dot = b.length() > 0;
        }
        return b.toString();
    }
}
