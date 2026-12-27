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


    /** Six looks, one arrangement each, and no two cards the same shape in a different colour. */
    @Test public void sixLooksOnePerArrangement() {
        assertEquals("six looks, the arrangements he named", 6, Presets.ALL.length);
        java.util.Set<Object> shapes = new java.util.HashSet<>();
        for (Presets.Preset p : Presets.ALL)
            assertTrue("two looks share a shape: " + p.name(), shapes.add(p.layout + "/" + p.meter));
        for (Presets.Preset p : Presets.ALL)
            assertTrue("the black variant is not a card: " + p.name(), p.theme != UiKit.THEME_AMOLED);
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
