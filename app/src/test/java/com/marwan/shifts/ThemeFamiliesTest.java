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

    @Test public void everyFamilyGivesTwoChoices() {
        // the eight he approved, plus the merged look, which is additive and sits last so no stored row moves
        assertEquals("nine designs", 9, UiKit.FAMILIES.length);
        assertEquals("each with a day and a night", 18, UiKit.CHOICES.length);
        for (int i = 0; i < UiKit.FAMILIES.length; i++) {
            UiKit.Family f = UiKit.FAMILIES[i];
            assertEquals("row " + i + " opens on its day side", f.day, UiKit.CHOICES[i * 2]);
            assertEquals("row " + i + " carries its night side", f.night, UiKit.CHOICES[i * 2 + 1]);
            // monet is a dynamic family: its two sides are wallpaper colours, not a stored palette
            if (!UiKit.themeAt(f.day).dynamic) {
                assertTrue("the day side is a light look", UiKit.themeAt(f.day).light);
                assertFalse("the night side is not", UiKit.themeAt(f.night).light);
            }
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
