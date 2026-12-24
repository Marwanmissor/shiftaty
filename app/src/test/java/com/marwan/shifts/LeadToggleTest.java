package com.marwan.shifts;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * A chosen alert is a switch (his voice note, 24 December): tapping the chip he already has takes it away, and the
 * chips he does not have add it while there is room. The × beside an alert reads the same rule, so the two cannot
 * disagree about what the list is.
 */
public class LeadToggleTest {

    @Test public void aChosenAlertComesOff() {
        assertArrayEquals(new int[]{360}, DataLayer.leadsToggled(new int[]{360, 60}, 60));
        assertArrayEquals(new int[]{}, DataLayer.leadsToggled(new int[]{60}, 60));
    }

    @Test public void anUnchosenAlertGoesOnWhileThereIsRoom() {
        assertArrayEquals(new int[]{60, 360}, DataLayer.leadsToggled(new int[]{60}, 360));
        assertArrayEquals(new int[]{360}, DataLayer.leadsToggled(new int[]{}, 360));
    }

    /** At the cap nothing new enters, but a chosen one still comes off: that is how he makes room. */
    @Test public void atTheCapNothingIsAddedAndAChosenOneStillComesOff() {
        int[] three = {30, 60, 120};
        assertArrayEquals(three, DataLayer.leadsToggled(three, 360));
        assertArrayEquals(new int[]{30, 120}, DataLayer.leadsToggled(three, 60));
        assertTrue(DataLayer.atCap(three));
    }

    @Test public void anAlertIsKeptInTheDaysRange() {
        assertArrayEquals(new int[]{1440}, DataLayer.leadsToggled(new int[]{}, 5000));
        assertEquals(0, DataLayer.leadsToggled(new int[]{}, 0).length);
    }
}
