package com.marwan.shifts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The six families he approved: a day and a night for each design, with the follow-system choice beside them. Cutting
 * a look from the list must never leave a phone on nothing.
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
            // AMOLED is a surface that is one colour by nature, so its two sides are the same look on purpose
            assertTrue("row " + i + " is a design", f.day != f.night || UiKit.themeAt(f.day).amoled);
            assertEquals("row " + i + " opens on its day side", f.day, UiKit.CHOICES[i * 2]);
            assertEquals("row " + i + " carries its night side", f.night, UiKit.CHOICES[i * 2 + 1]);
            // monet is a dynamic family: its two sides are wallpaper colours, not a stored palette
            // a family with one look on both sides has no day side to be light: it is dark by nature
            if (!UiKit.themeAt(f.day).dynamic && f.day != f.night) {
                assertTrue("the day side is a light look", UiKit.themeAt(f.day).light);
                assertFalse("the night side is not", UiKit.themeAt(f.night).light);
            }
        }
    }

    /**
     * Liquid Glass is the app's own look and opens the list, and the merged default it replaced - the wallpaper's
     * accent on black or on white - is offered nowhere. The merged rows are still in the table because a phone that
     * saved one has to land somewhere, and that somewhere is Liquid Glass.
     */
    @Test public void theAppsOwnLookIsFirstAndTheOldDefaultIsGone() {
        assertEquals("Liquid Glass opens the list", UiKit.THEME_GLASS_DAY, UiKit.FAMILIES[0].day);
        assertEquals("on its night side", UiKit.THEME_GLASS_NIGHT, UiKit.FAMILIES[0].night);
        for (UiKit.Family f : UiKit.FAMILIES) {
            assertFalse("the merged default is not offered", UiKit.merged(f.day) || UiKit.merged(f.night));
            assertTrue("the old default's day side is not offered", f.day != 1 && f.night != 1);
            assertTrue("nor its night side", f.day != 0 && f.night != 0);
        }
    }

    @Test public void theFollowSystemChoiceIsNotAFamily() {
        assertTrue(UiKit.isChoice(UiKit.FOLLOW_SYSTEM));
        for (int c : UiKit.CHOICES) assertTrue("a kept look is a choice", UiKit.isChoice(c));
    }

    /**
     * The rule this replaces was "a dropped look lands on the app's own family, Liquid Glass". The sealed release plan
     * names AMOLED (#5, index 4) as the default, so a dropped look lands on that family's side, and the side it lands
     * on is still the one it was: a light look on the day side, a dark one on the night side.
     */
    @Test public void aDroppedLookLandsOnTheDefaultFamily() {
        // 21 is the day side of Sunset and 20 its night side, and Sunset is not in the eight
        assertTrue("Sunset is not offered any more", !UiKit.isChoice(21) && !UiKit.isChoice(20));
        UiKit.Family def = UiKit.FAMILIES[Selection.AMOLED_FAMILY];
        assertEquals("a light look lands on the day side", def.day, UiKit.kept(21));
        assertEquals("a dark look lands on the night side", def.night, UiKit.kept(20));
    }

    @Test public void aKeptLookStaysItself() {
        for (int c : UiKit.CHOICES) assertEquals(c, UiKit.kept(c));
        assertEquals(UiKit.FOLLOW_SYSTEM, UiKit.kept(UiKit.FOLLOW_SYSTEM));
    }
}
