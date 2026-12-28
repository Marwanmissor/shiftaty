package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The high-contrast guard, with the numbers the file of 26 December gives it (work order 90, section 4): body >= 15,
 * small >= 13 (held at 14 here), micro >= 12, nav icon >= 24, line >= 1.25, a 2dp card border, a divider at 3.0:1 on
 * the ground and on the card, and the bar docked flat - whatever look he picked, not only the high-contrast look.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class HighContrastGuardTest {

    private static MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void everyLookKeepsTheFilesFloorsInHighContrast() {
        MainActivity a = activity();
        int[] themes = {UiKit.THEME_HIGH_CONTRAST, UiKit.THEME_HIGH_CONTRAST_NIGHT};
        for (int t : themes) {
            for (int i = 0; i < LayoutSpec.ALL.length; i++) {
                UiKit.LAYOUT = i;
                UiKit.Skin s = UiKit.skinFor(a, t);
                String where = "look " + i + " in theme " + t;
                assertTrue(where + ": body is " + s.spec.body, s.spec.body >= 15);
                assertTrue(where + ": small is " + s.spec.small, s.spec.small >= 14);
                assertTrue(where + ": micro is " + s.spec.micro, s.spec.micro >= 12);
                assertTrue(where + ": nav icon is " + s.spec.navIcon, s.spec.navIcon >= 24);
                assertTrue(where + ": line is " + s.spec.lineMul, s.spec.lineMul >= 1.25f);
                assertTrue(where + ": the ladder still climbs",
                        s.spec.micro <= s.spec.small && s.spec.small <= s.spec.body
                                && s.spec.body <= s.spec.title && s.spec.title <= s.spec.display);
                assertEquals(where + ": a 2dp border", 2, s.cardBorderDp);
                assertEquals(where + ": and the cards wear it", 2, s.guardBorderDp);
                assertEquals(where + ": the bar is docked flat", LayoutSpec.NavBarMode.DOCKED_FLAT, s.spec.nav);
                assertTrue(where + ": the divider reads on the ground, " + UiKit.contrast(s.line, s.bg),
                        UiKit.contrast(s.line, s.bg) >= 3.0);
                assertTrue(where + ": and on the card, " + UiKit.contrast(s.line, s.card),
                        UiKit.contrast(s.line, s.card) >= 3.0);
                assertTrue(where + ": the skin's own steps hold the floor",
                        s.m.micro >= 12 && s.m.small >= 14);
            }
        }
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void aLookInAnOrdinaryPaletteKeepsItsOwnNumbers() {
        MainActivity a = activity();
        // a look with no border of its own and its own line. Nothing here is high contrast, so the guard must not
        // touch it.
        UiKit.LAYOUT = 7;
        UiKit.Skin s = UiKit.skinFor(a, UiKit.THEME_LIGHT);
        assertEquals("the look keeps its own line", LayoutSpec.ALL[7].lineMul, s.spec.lineMul, 0.001f);
        assertEquals("and its own border", LayoutSpec.ALL[7].borderDp, s.cardBorderDp);
        assertEquals("and no guard added one", 0, s.guardBorderDp);
        assertEquals("and its own bar", LayoutSpec.ALL[7].nav, s.spec.nav);
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }
}
