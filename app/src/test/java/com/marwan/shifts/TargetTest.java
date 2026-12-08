package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;

/** The target is typed in shifts and stored in hours, and an old saved hour value must read back unchanged. */
public class TargetTest {
    @Test public void hisNumbers() {
        assertEquals(204, DataLayer.shiftsToHours(17));      // Air Force: 17 shifts
        assertEquals(180, DataLayer.shiftsToHours(15));      // Sednaoui: 15 shifts
        assertEquals(17, DataLayer.hoursToShifts(204));      // an install that saved 204 hours shows 17
        assertEquals(15, DataLayer.hoursToShifts(180));
    }

    @Test public void shiftLengthSelector() {
        assertEquals(17, DataLayer.shiftsFor(204, 12));
        assertEquals(15, DataLayer.shiftsFor(180, 12));
        assertEquals(10, DataLayer.shiftsFor(180, 18));      // 10 shifts x 18h
        assertEquals(8, DataLayer.shiftsFor(192, 24));
        assertEquals(17, DataLayer.shiftsFor(204, 0));        // nonsense unit falls back to 12
    }

    @Test public void roundTrip() {
        for (int sh = 0; sh <= 40; sh++) assertEquals(sh * 12, DataLayer.shiftsToHours(DataLayer.hoursToShifts(sh * 12)));
        assertEquals(0, DataLayer.shiftsToHours(-3));
    }
}
