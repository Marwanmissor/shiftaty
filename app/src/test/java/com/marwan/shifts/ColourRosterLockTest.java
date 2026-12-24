package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * A colour is unique inside a roster and only inside one (his voice note, 24 December): the same colour for a hospital
 * in roster 1 and another in roster 2 is fine, a hospital's own colour is never a clash with itself, and a hospital
 * brought into a roster brings its colour with it, which then locks it there.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ColourRosterLockTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        int c0 = MainActivity.PALETTE[0], c1 = MainActivity.PALETTE[1], c2 = MainActivity.PALETTE[2];
        a.sp.edit().clear()
                .putString("hids", "0,1,2")
                .putString("h0", "صيدناوي").putInt("hc0", c0).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("hc1", c1).putString("hrs1", "1")
                .putString("h2", "المعادي").putInt("hc2", c0).putString("hrs2", "2")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void aColourIsTakenInsideItsRosterOnly() {
        MainActivity a = open();
        int c0 = MainActivity.PALETTE[0];
        assertEquals("in roster 1 the colour belongs to the first hospital", 0, a.colourOwner(c0, 1, -1));
        assertEquals("in roster 2 the same colour belongs to the third one", 2, a.colourOwner(c0, 2, -1));
        assertEquals("and a free colour belongs to nobody", -1, a.colourOwner(MainActivity.PALETTE[5], 1, -1));
    }

    @Test public void aHospitalKeepsItsOwnColourSelectable() {
        MainActivity a = open();
        int c0 = MainActivity.PALETTE[0];
        assertEquals("the hospital that wears it can pick it again", -1, a.colourOwner(c0, 1, 0));
    }

    @Test public void aHospitalBroughtIntoARosterBringsItsColourWithIt() {
        MainActivity a = open();
        int c2 = MainActivity.PALETTE[2];
        a.sp.edit().putString("hrs1", "1,2").commit();   // the second hospital joins roster 2 as well
        a.hidsC = null;
        assertEquals("its own colour is still its own", -1, a.colourOwner(c2, 2, 1));
        int c0 = MainActivity.PALETTE[0];
        assertEquals("and the colour it wears is locked for the others there", 2, a.colourOwner(c0, 2, -1));
    }

    @Test public void thePaletteIsWiderThanARosterSoLockingCannotStrandHim() {
        MainActivity a = open();
        assertTrue("ten colours for a roster of four", MainActivity.PALETTE.length > DataLayer.MAX_PER_ROSTER);
    }
}
