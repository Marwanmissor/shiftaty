package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

/**
 * Each day's answer buttons carry their own request code (reviewer item 7).
 *
 * The code was 30000 + kind*1000 + hospital*10 + bit, with no day in it: last night's notification and tonight's got
 * the same code, FLAG_UPDATE_CURRENT handed a tap the older intent, and the answer was written on yesterday. Kind and
 * hospital also collided (D at hospital 1 and N at hospital 0).
 */
public class AskActionCodeTest {

    @Test public void twoDaysNeverShareACode() {
        int lastNight = Reminder.actionCode("2026-12-22", 1, 0, 0);
        int tonight = Reminder.actionCode("2026-12-23", 1, 0, 0);
        assertNotEquals("a day later is a different code", lastNight, tonight);
    }

    @Test public void theSameRowOnTheSameDayKeepsItsCode() {
        assertEquals(Reminder.actionCode("2026-12-23", 1, 2, 3), Reminder.actionCode("2026-12-23", 1, 2, 3));
    }

    @Test public void kindHospitalAndBitAreAllInIt() {
        int base = Reminder.actionCode("2026-12-23", 0, 1, 0);
        assertNotEquals("another kind", base, Reminder.actionCode("2026-12-23", 1, 0, 0));
        assertNotEquals("another hospital", base, Reminder.actionCode("2026-12-23", 0, 2, 0));
        assertNotEquals("another answer", base, Reminder.actionCode("2026-12-23", 0, 1, 1));
    }

    @Test public void theCodeStaysAnInt() {
        int far = Reminder.actionCode("2099-12-31", 9, 9, 9);
        assertEquals("a positive int, not an overflow: " + far, true, far > 0);
        assertEquals("and the day itself reads back", 1, Reminder.dayCode("2000-01-02"));
        assertEquals(0, Reminder.dayCode("2000-01-01"));
    }
}
