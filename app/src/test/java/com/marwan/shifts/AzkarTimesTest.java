package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The adhkar reminders fire at the same clock times every day, inside the day, and never twice on the same dhikr.
 * His decision of 27 December: fixed hours, not a rolling timer, and nothing at night.
 */
public class AzkarTimesTest {

    @Test public void theTwoSlotsFollowThePrayerTimesWhenTheDayHasThem() {
        int[] s = AzkarTimes.slots("05:12", "15:40");
        assertEquals("the morning is Fajr", 5 * 60 + 12, s[AzkarTimes.MORNING]);
        assertEquals("the evening is Asr", 15 * 60 + 40, s[AzkarTimes.EVENING]);
    }

    @Test public void withoutThemTheTwoFixedHoursStand() {
        int[] s = AzkarTimes.slots(null, "");
        assertEquals(7 * 60, s[AzkarTimes.MORNING]);
        assertEquals(18 * 60, s[AzkarTimes.EVENING]);
    }

    @Test public void nothingFiresAtNight() {
        // a summer Fajr before five, and an Asr that a winter day puts past ten
        int[] s = AzkarTimes.slots("03:41", "22:35");
        assertEquals("a Fajr before five waits for five", 5 * 60, s[AzkarTimes.MORNING]);
        assertEquals("an Asr past ten stops at ten", 22 * 60, s[AzkarTimes.EVENING]);
        for (int m : s) {
            assertTrue("no reminder before five", m >= AzkarTimes.DAY_FROM);
            assertTrue("no reminder after ten at night", m <= AzkarTimes.DAY_TO);
        }
    }

    @Test public void theWindowEdgesAreInsideIt() {
        assertEquals(5 * 60, AzkarTimes.clamp(5 * 60));
        assertEquals(22 * 60, AzkarTimes.clamp(22 * 60));
        assertEquals(5 * 60, AzkarTimes.clamp(0));
        assertEquals(22 * 60, AzkarTimes.clamp(23 * 60 + 59));
    }

    @Test public void theCursorWalksTheBookAndWraps() {
        assertEquals(0, AzkarTimes.next(0, 5));
        assertEquals(4, AzkarTimes.next(4, 5));
        assertEquals("the last one leads back to the first", 0, AzkarTimes.next(5, 5));
        assertEquals("a cursor left past the end comes back inside", 2, AzkarTimes.next(12, 5));
        assertEquals("an empty book cannot point anywhere", 0, AzkarTimes.next(3, 0));
    }
}
