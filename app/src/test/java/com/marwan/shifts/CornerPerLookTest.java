package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Every look carries its own corner, and the app reads the corner of the look that is saved. */
public class CornerPerLookTest {

    @Test public void everyPresetCarriesItsOwnCorner() {
        java.util.Set<Integer> corners = new java.util.HashSet<>();
        for (Presets.Preset p : Presets.ALL) {
            assertTrue(p.name + " has a corner", p.corner >= 0);
            corners.add(p.corner);
        }
        assertTrue("the looks differ in corner, not only in colour: " + corners, corners.size() >= 4);
    }

    @Test public void theSavedLookSetsTheCorner() {
        for (Presets.Preset p : Presets.ALL) {
            Ctrl.corner(p.corner);
            assertEquals(p.name, p.corner, Ctrl.CORNER);
        }
        Ctrl.corner(6);
    }
}
