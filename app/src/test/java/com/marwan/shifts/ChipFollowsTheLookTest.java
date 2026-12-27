package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The status chips under today's shift take the corner of the look that is saved. They are drawn by the control
 * language layer, which reads one corner number, so the proof has to be taken with a preset applied - a frame that
 * opens a theme without picking a preset draws the default corner and says nothing about the phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ChipFollowsTheLookTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @org.junit.After public void real() { TestClock.real(); }

    @Test public void everySavedLookGivesItsOwnChip() {
        java.util.Set<Integer> corners = new java.util.HashSet<>();
        for (Presets.Preset p : Presets.ALL) {
            Presets.applyShape(a, p);
            assertEquals("the chip's corner is the look's: " + p.name(), p.corner, Ctrl.chipRadius());
            corners.add(Ctrl.chipRadius());
        }
        assertTrue("the looks do not share one chip: " + corners, corners.size() >= 4);
    }

    /** A phone on a palette that is not one of the six keeps its shape, and with it the shape's chip. */
    @Test public void aPaletteWithNoCardKeepsItsChipShape() {
        for (Presets.Preset p : Presets.ALL) {
            Ctrl.corner(Presets.current(Selection.familyOf(UiKit.THEME_AMOLED), new Shape(p.layout, p.meter)).corner);
            assertEquals("the black palette keeps the shape's chip: " + p.name(), p.corner, Ctrl.chipRadius());
        }
        Ctrl.corner(6);
    }
}
