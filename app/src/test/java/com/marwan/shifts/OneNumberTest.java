package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * One place writes a figure: the app's digits, and a decimal isolated so the bidi algorithm cannot reorder it inside
 * an Arabic sentence. Both figures that print a count - the shift count and the plain number - ask it, and an integer
 * is left exactly as it was, because an integer is one run already.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class OneNumberTest {

    private static final String LRI = "\u2066", PDI = "\u2069";

    @Test public void aDecimalIsIsolatedAndAnIntegerIsNot() {
        Robolectric.buildActivity(MainActivity.class).setup().get();
        String dec = Loc.num("12.5");
        assertTrue("starts isolated: " + dec, dec.startsWith(LRI));
        assertTrue("ends isolated: " + dec, dec.endsWith(PDI));
        assertTrue("in his digits: " + dec, dec.contains("١٢") && dec.contains("٥"));
        String whole = Loc.num("17");
        assertFalse("an integer needs no isolation: " + whole, whole.contains(LRI));
        assertEquals("and it is his digits", "١٧", whole);
    }

    @Test public void bothFiguresAskTheSamePlace() {
        Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals("the plain number", Loc.num("12.5"), DataLayer.numLoc(12.5));
        assertEquals("the shift count", Loc.num("12.5"), DataLayer.unitNum(12.5));
        assertEquals("a whole count too", Loc.num("21"), DataLayer.unitNum(21));
    }

    @Test public void theEnglishFigureIsIsolatedTheSameWay() {
        Loc.en = true;
        try {
            assertEquals("isolated decimal", LRI + "12.5" + PDI, Loc.num("12.5"));
            assertEquals("plain integer", "17", Loc.num("17"));
        } finally {
            Loc.en = false;
        }
    }
}
