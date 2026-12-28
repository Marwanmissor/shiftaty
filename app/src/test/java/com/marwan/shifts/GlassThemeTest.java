package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Liquid Glass is the app's own look and the default, the picker draws six families, and a man who saved a look
 * before there were six lands on the right one instead of on whatever now holds his number.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class GlassThemeTest {

    static SharedPreferences prefs() {
        SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("shifts", 0);
        sp.edit().clear().commit();
        return sp;
    }

    @Test public void thereAreSixFamiliesAndLiquidGlassIsTheFirst() {
        assertEquals("six families", 6, UiKit.FAMILIES.length);
        assertEquals(UiKit.THEME_GLASS_DAY, UiKit.FAMILIES[0].day);
        assertEquals(UiKit.THEME_GLASS_NIGHT, UiKit.FAMILIES[0].night);
        assertTrue("the day side is light", UiKit.themeAt(UiKit.THEME_GLASS_DAY).light);
        assertFalse("and the night side is not", UiKit.themeAt(UiKit.THEME_GLASS_NIGHT).light);
        assertFalse("nor is it true black: the ground is #080B12", UiKit.themeAt(UiKit.THEME_GLASS_NIGHT).amoled);
        // the five that stay, in the order the picker draws them
        assertEquals(UiKit.THEME_INK, UiKit.FAMILIES[1].day);
        assertEquals(UiKit.THEME_EMERALD, UiKit.FAMILIES[2].day);
        assertEquals(UiKit.THEME_SANDSTONE, UiKit.FAMILIES[3].day);
        assertEquals(UiKit.THEME_AMOLED, UiKit.FAMILIES[4].day);
        assertEquals(UiKit.THEME_HIGH_CONTRAST, UiKit.FAMILIES[5].day);
    }

    /**
     * The rule this replaces was "a fresh install follows the phone on Liquid Glass". The sealed release plan names
     * the default look as AMOLED (#5, index 4), so a fresh install opens on that family; it still follows the phone's
     * side, which for AMOLED is the same palette on both sides.
     */
    @Test public void aFreshInstallOpensOnThePlanDefaultLook() {
        Selection s = Selection.read(prefs());
        assertEquals("the plan's default family: AMOLED", Selection.AMOLED_FAMILY, s.family);
        assertEquals(Selection.FOLLOW, s.mode);
        assertEquals("and the same look whichever side the phone is on",
                UiKit.THEME_AMOLED, new Selection(Selection.AMOLED_FAMILY, Selection.DAY).id(null));
        assertEquals(UiKit.THEME_AMOLED, new Selection(Selection.AMOLED_FAMILY, Selection.NIGHT).id(null));
    }

    @Test public void aSavedLookLandsOnItsFamilyAndNotOnWhateverHoldsItsNumber() {
        // the eight that were there: merge, ink, emerald, sandstone, swiss, timetable, high contrast, monet
        int[][] onto = {{0, 0}, {1, 1}, {2, 2}, {3, 3}, {4, 0}, {5, 0}, {6, 5}, {7, 0}};
        for (int[] pair : onto) {
            SharedPreferences sp = prefs();
            sp.edit().putInt("themeFam", pair[0]).putInt("themeMode", Selection.NIGHT)
                    .putBoolean("themeSel", true).commit();
            Selection s = Selection.read(sp);
            assertEquals("family " + pair[0] + " lands on " + pair[1], pair[1], s.family);
            assertEquals("and the side he chose is kept", Selection.NIGHT, s.mode);
        }
    }

    @Test public void theMigrationHappensOnceAndDoesNotMoveAgain() {
        SharedPreferences sp = prefs();
        sp.edit().putInt("themeFam", 6).putBoolean("themeSel", true).commit();
        assertEquals(5, Selection.read(sp).family);
        // he then picks Liquid Glass by hand: the next read must not carry him back to high contrast
        sp.edit().putInt("themeFam", 0).commit();
        assertEquals(0, Selection.read(sp).family);
    }

    /**
     * Every theme draws the corner its own metrics name. This used to assert a 14dp floor in every direction; he has
     * since asked for each theme to have its own shape, so the floor is gone and the assertion is that the corners
     * come from the theme, not from one number shared by all of them.
     */
    @Test public void everyThemeDrawsItsOwnCorner() {
        java.util.Set<Integer> cards = new java.util.HashSet<>(), pills = new java.util.HashSet<>();
        for (int t = 0; t < UiKit.themeCount(); t++) {
            UiKit.applyTheme(RuntimeEnvironment.getApplication(), t);
            int card = UiKit.themeAt(t).m.radius, pill = UiKit.themeAt(t).m.radiusPill;
            assertTrue("theme " + t + " has a card corner", card >= 0);
            assertTrue("theme " + t + " has a pill corner", pill >= 0);
            cards.add(card); pills.add(pill);
        }
        assertTrue("the themes differ in card shape: " + cards, cards.size() >= 4);
        assertTrue("and in pill shape: " + pills, pills.size() >= 4);
    }
}
