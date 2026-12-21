package com.marwan.shifts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The eight families he approved: sixteen choices, a day and a night for each design, with the follow-system choice
 * beside them. Cutting a look from the list must never leave a phone on nothing.
 */
public class ThemeFamiliesTest {

    /**
     * The facts, not the positions: a family is one design with two sides, every family hands the picker both of
     * them, and the merged default is in the list exactly once. How many families there are, and where one sits, is
     * a decision that changes; that each one yields two choices does not.
     */
    @Test public void everyFamilyGivesTwoChoices() {
        assertTrue("there is at least one family", UiKit.FAMILIES.length >= 1);
        assertEquals("each family with a day and a night", UiKit.FAMILIES.length * 2, UiKit.CHOICES.length);
        for (int i = 0; i < UiKit.FAMILIES.length; i++) {
            UiKit.Family f = UiKit.FAMILIES[i];
            assertTrue("row " + i + " is a design", f.day != f.night);
            assertEquals("row " + i + " opens on its day side", f.day, UiKit.CHOICES[i * 2]);
            assertEquals("row " + i + " carries its night side", f.night, UiKit.CHOICES[i * 2 + 1]);
            // monet is a dynamic family: its two sides are wallpaper colours, not a stored palette
            if (!UiKit.themeAt(f.day).dynamic) {
                assertTrue("the day side is a light look", UiKit.themeAt(f.day).light);
                assertFalse("the night side is not", UiKit.themeAt(f.night).light);
            }
        }
    }

    /** The default he set is offered once, and the look it replaced is offered nowhere. */
    @Test public void theDefaultIsInTheListOnceAndTheOldOneIsGone() {
        int merged = 0;
        for (UiKit.Family f : UiKit.FAMILIES) if (UiKit.merged(f.day) && UiKit.merged(f.night)) merged++;
        assertEquals("the merged default is one family", 1, merged);
        assertEquals("and it is the one the app opens on", UiKit.THEME_MERGE_DAY, UiKit.FAMILIES[0].day);
        for (UiKit.Family f : UiKit.FAMILIES) {
            assertTrue("the old default's day side is not offered", f.day != 1 && f.night != 1);
            assertTrue("nor its night side", f.day != 0 && f.night != 0);
        }
    }

    @Test public void theFollowSystemChoiceIsNotAFamily() {
        assertTrue(UiKit.isChoice(UiKit.FOLLOW_SYSTEM));
        for (int c : UiKit.CHOICES) assertTrue("a kept look is a choice", UiKit.isChoice(c));
    }

    @Test public void aDroppedLookLandsOnTheAppsOwnFamily() {
        // 21 is the day side of Sunset and 20 its night side, and Sunset is not in the eight
        assertTrue("Sunset is not offered any more", !UiKit.isChoice(21) && !UiKit.isChoice(20));
        assertEquals("a light look lands on the day side", UiKit.FAMILIES[0].day, UiKit.kept(21));
        assertEquals("a dark look lands on the night side", UiKit.FAMILIES[0].night, UiKit.kept(20));
    }

    @Test public void aKeptLookStaysItself() {
        for (int c : UiKit.CHOICES) assertEquals(c, UiKit.kept(c));
        assertEquals(UiKit.FOLLOW_SYSTEM, UiKit.kept(UiKit.FOLLOW_SYSTEM));
    }
}
