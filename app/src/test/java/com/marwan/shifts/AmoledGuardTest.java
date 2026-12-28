package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The AMOLED guard (work order 90, section 4, third guard): the ground is pinned to true black, the divider reads on it
 * at 2.0:1, and a one-panel look does not float its bar on nothing. The aurora already stops on this look, so the
 * motion half of the guard is held by AuroraView.start rather than by a second switch here.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class AmoledGuardTest {

    private static MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void everyLookOnTrueBlackIsBlackAndItsLinesRead() {
        MainActivity a = activity();
        for (int i = 0; i < LayoutSpec.ALL.length; i++) {
            UiKit.LAYOUT = i;
            UiKit.Skin s = UiKit.skinFor(a, UiKit.THEME_AMOLED);
            String where = "look " + i;
            assertEquals(where + ": the ground is true black", 0xFF000000, s.bg);
            assertTrue(where + ": the divider reads on black, " + UiKit.contrast(s.line, s.bg),
                    UiKit.contrast(s.line, s.bg) >= 2.0);
            assertTrue(where + ": and on the card, " + UiKit.contrast(s.line, s.card),
                    UiKit.contrast(s.line, s.card) >= 2.0);
            if (s.spec.surface == LayoutSpec.SurfaceMode.SINGLE_PANEL)
                assertTrue(where + ": a panel does not float its bar on true black",
                        s.spec.nav != LayoutSpec.NavBarMode.FLOATING_FLAT);
        }
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void anOrdinaryPaletteKeepsItsBarAndItsGround() {
        MainActivity a = activity();
        // look 0 floats its bar by its own row, and that is not the guard's business on a normal palette
        UiKit.LAYOUT = 0;
        UiKit.Skin light = UiKit.skinFor(a, UiKit.THEME_LIGHT);
        assertEquals("the look keeps the bar its row asks for", LayoutSpec.NavBarMode.FLOATING_FLAT, light.spec.nav);
        assertTrue("and its own ground", light.bg != 0xFF000000);
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void theDefaultLookIsUnchangedByItsOwnGuard() {
        MainActivity a = activity();
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
        UiKit.Skin s = UiKit.skinFor(a, UiKit.THEME_AMOLED);
        assertEquals("the default look already drew a transparent flat bar", LayoutSpec.NavBarMode.TRANSPARENT_FLAT,
                s.spec.nav);
        assertEquals("and already sat on true black", 0xFF000000, s.bg);
        // its own hairline was 1.957:1 on black, just under the file's 2.0 - the guard lifts it, and that is the only
        // thing the guard changes about this look
        assertTrue("its line now reads on black", UiKit.contrast(s.line, s.bg) >= 2.0);
    }
}
