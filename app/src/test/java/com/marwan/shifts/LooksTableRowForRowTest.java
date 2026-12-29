package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The twenty-look table governs every look, row for row: surface, bar mode, corners, type ladder and meter style. His
 * instruction of 28 December is that nothing of ours is substituted for a row, so this walks all twenty in a palette no
 * guard touches and holds each one against its own row in the table.
 *
 * Two guards move a bar, and both are the work order's own words rather than a preference: the high-contrast guard
 * docks the bar whatever look is on screen, and the AMOLED guard stops a one-panel look from floating its bar on true
 * black. Those two are named here so the exception is on the record instead of hidden inside a loop.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class LooksTableRowForRowTest {

    private static MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void everyLookKeepsItsOwnRow() {
        MainActivity a = activity();
        for (int i = 0; i < LayoutSpec.ALL.length; i++) {
            UiKit.LAYOUT = i;
            // the emerald day side: no guard touches it, so the row is drawn as the table writes it
            UiKit.Skin s = UiKit.skinFor(a, UiKit.THEME_EMERALD);
            LayoutSpec row = LayoutSpec.ALL[i];
            String where = "look " + i;
            assertEquals(where + ": the index is its own", i, s.spec.id);
            assertEquals(where + ": the surface", row.surface, s.spec.surface);
            assertEquals(where + ": the bar", row.nav, s.spec.nav);
            assertEquals(where + ": the meter", row.meter, s.spec.meter);
            assertEquals(where + ": the display step", row.display, s.spec.display);
            assertEquals(where + ": the title step", row.title, s.spec.title);
            assertEquals(where + ": the body step", row.body, s.spec.body);
            assertEquals(where + ": the small step", row.small, s.spec.small);
            assertEquals(where + ": the micro step", row.micro, s.spec.micro);
            assertEquals(where + ": the line", row.lineMul, s.spec.lineMul, 0.001f);
            assertEquals(where + ": the card corner", row.cardRadius, s.spec.cardRadius);
            assertEquals(where + ": the chip corner", row.chipRadius, s.spec.chipRadius);
            assertEquals(where + ": the control corner", row.ctrlRadius, s.spec.ctrlRadius);
            assertEquals(where + ": the nav height", row.navHeight, s.spec.navHeight);
            assertEquals(where + ": the nav icon", row.navIcon, s.spec.navIcon);
            assertEquals(where + ": the border", row.borderDp, s.spec.borderDp);
        }
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void theOnlyTwoRowsAGuardMovesAreTheReportsOwnWords() {
        MainActivity a = activity();
        for (int i = 0; i < LayoutSpec.ALL.length; i++) {
            UiKit.LAYOUT = i;
            LayoutSpec row = LayoutSpec.ALL[i];
            // the high-contrast guard docks the bar, whatever the look asked for
            assertEquals("look " + i + " in high contrast docks its bar", LayoutSpec.NavBarMode.DOCKED_FLAT,
                    UiKit.skinFor(a, UiKit.THEME_HIGH_CONTRAST).spec.nav);
            // the AMOLED guard stops a one-panel look from floating its bar on true black
            LayoutSpec.NavBarMode amoled = UiKit.skinFor(a, UiKit.THEME_AMOLED).spec.nav;
            boolean panelFloats = row.surface == LayoutSpec.SurfaceMode.SINGLE_PANEL
                    && row.nav == LayoutSpec.NavBarMode.FLOATING_FLAT;
            assertEquals("look " + i + " on true black", panelFloats ? LayoutSpec.NavBarMode.TRANSPARENT_FLAT : row.nav,
                    amoled);
        }
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void theDefaultLookIsTheTablesLookFive() {
        // the sealed plan's own words: the app defaults to look #5, AMOLED, index 4
        assertEquals("the default is index 4", 4, LayoutSpec.DEFAULT);
        assertEquals("and it is a one-panel look with the bars meter",
                LayoutSpec.SurfaceMode.SINGLE_PANEL, LayoutSpec.ALL[4].surface);
        assertEquals("and the table gives it the transparent flat bar",
                LayoutSpec.NavBarMode.TRANSPARENT_FLAT, LayoutSpec.ALL[4].nav);
        assertTrue("and its meter is the bars one", LayoutSpec.ALL[4].meter == LayoutSpec.MeterStyle.BARS);
    }
}
