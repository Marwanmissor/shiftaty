package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A second hospital starts on a colour nobody in the roster wears. It used to start on the palette's first colour
 * whether or not the hospital beside it wore it, so adding a second one and saving without picking a colour gave two
 * hospitals the same one: the defect the colour lock exists to stop, on the one path the lock cannot reach.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NewHospitalColourTest {

    @Test public void aNewHospitalStartsOnAFreeColour() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي")
                .putInt("hc0", MainActivity.PALETTE[0]).putInt("htu_0", 12).commit();
        a.hidsC = null;
        int roster = a.activeRoster();
        assertEquals("the first colour is taken by the hospital that wears it", 0, a.colourOwner(MainActivity.PALETTE[0], roster, -1));
        assertEquals("so the new one starts on the next free colour",
                MainActivity.PALETTE[1], a.firstFreeColour(roster, 7));
    }

    /** The form asks for that colour, not for the palette's first: the fix is worth nothing if the path ignores it. */
    @Test public void theFormAsksForTheFreeColour() throws Exception {
        String src = new String(java.nio.file.Files.readAllBytes(
                new java.io.File("src/main/java/com/marwan/shifts/SetupScreen.java").toPath()), "UTF-8");
        assertTrue("the hospital form defaults a new record to the first free colour",
                src.contains("a.firstFreeColour(rosterForColour, hid)"));
    }
}
