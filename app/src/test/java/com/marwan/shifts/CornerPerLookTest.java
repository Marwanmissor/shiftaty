package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Every look carries its own corner, and the app reads the corner of the look that is saved. */
public class CornerPerLookTest {

    @Test public void everyPresetCarriesItsOwnCorner() {
        java.util.Set<Integer> corners = new java.util.HashSet<>();
        for (Presets.Preset p : Presets.ALL) {
            assertTrue(p.name() + " has a corner", p.corner >= 0);
            corners.add(p.corner);
        }
        assertTrue("the looks differ in corner, not only in colour: " + corners, corners.size() >= 4);
    }


    /**
     * Twenty looks, one per row of the looks table of 26 December, in its order. The rule this replaces was "six looks,
     * one arrangement each, and the black variant is not a card": the release plan makes twenty looks and makes AMOLED
     * look #5 with a panel of its own, so both halves of that rule are gone. What is checked instead is that every look
     * stands on its own row of the table: its index, the corners it draws with, and one of the three meters the table
     * names.
     */
    @Test public void twentyLooksOnePerRowOfTheTable() {
        assertEquals("twenty looks, the rows of the looks table", 20, Presets.ALL.length);
        assertEquals("and twenty architectures behind them", 20, LayoutSpec.ALL.length);
        java.util.Set<Integer> corners = new java.util.HashSet<>();
        for (int i = 0; i < Presets.ALL.length; i++) {
            Presets.Preset p = Presets.ALL[i];
            LayoutSpec lay = LayoutSpec.ALL[i];
            assertEquals("look " + (i + 1) + " stands on its own row: " + p.name(), i, p.layout);
            assertEquals("its meter is the table's: " + p.name(), lay.meter, p.meter);
            assertEquals("its chip corner is the table's: " + p.name(), lay.chipRadius, p.corner);
            assertEquals("its control corner is the table's: " + p.name(), lay.ctrlRadius, p.ctrlCorner);
            assertTrue("its name is in both languages: " + p.name(),
                    p.arName.length() > 0 && p.enName.length() > 0);
            corners.add(p.corner);
        }
        assertTrue("the looks differ in corner, not only in colour: " + corners, corners.size() >= 6);
        // the three meters the table names, and nothing else
        for (LayoutSpec lay : LayoutSpec.ALL)
            assertTrue("a meter from the table: " + lay.meter, lay.meter == LayoutSpec.MeterStyle.RING
                    || lay.meter == LayoutSpec.MeterStyle.BARS || lay.meter == LayoutSpec.MeterStyle.COMPACT);
        // the plan's default is look #5, AMOLED, at index 4
        assertEquals("the default look is AMOLED at index 4", 4, LayoutSpec.DEFAULT);
        assertEquals("and it is the AMOLED palette", UiKit.THEME_AMOLED, Presets.ALL[LayoutSpec.DEFAULT].theme);
    }


    /** A phone on a palette with no card keeps its shape and takes that shape's corner. */
    @Test public void aPaletteWithNoCardKeepsItsShape() {
        for (Presets.Preset p : Presets.ALL) {
            Presets.Preset got = Presets.current(Selection.familyOf(UiKit.THEME_AMOLED), new Shape(p.layout, p.meter));
            assertEquals("the shape survives a palette with no card: " + p.name(), p.meter, got.meter);
            assertEquals("and the corner comes with it: " + p.name(), p.corner, got.corner);
        }
    }

    @Test public void theSavedLookSetsTheCorner() {
        for (Presets.Preset p : Presets.ALL) {
            Ctrl.corner(p.corner);
            assertEquals(p.name(), p.corner, Ctrl.CORNER);
        }
        Ctrl.corner(6);
    }
}
