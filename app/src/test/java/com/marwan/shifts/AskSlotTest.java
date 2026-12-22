package com.marwan.shifts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/**
 * The pre-shift question's notification slot. It carried no date, so a D at hospital 0 asked today and again tomorrow
 * used one slot: tomorrow's question replaced today's, and today's was lost unanswered.
 */
public class AskSlotTest {

    @Test public void twoDaysDoNotShareASlot() {
        assertNotEquals(Reminder.askId("2026-12-22", 0, 0), Reminder.askId("2026-12-23", 0, 0));
    }

    @Test public void theSameDayAndShiftKeepTheirSlot() {
        assertEquals(Reminder.askId("2026-12-22", 0, 0), Reminder.askId("2026-12-22", 0, 0));
    }

    @Test public void aDifferentShiftOnTheSameDayIsItsOwnSlot() {
        assertNotEquals(Reminder.askId("2026-12-22", 0, 0), Reminder.askId("2026-12-22", 1, 0));
        assertNotEquals(Reminder.askId("2026-12-22", 0, 0), Reminder.askId("2026-12-22", 0, 1));
        assertNotEquals(Reminder.askId("2026-12-22", 0, 3), Reminder.askId("2026-12-22", 0, 13));
    }
}
