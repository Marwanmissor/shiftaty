package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;

/**
 * A track is found under its hospital in the roster that hospital is drawn in (reviewer M7).
 *
 * The lookup ran over the roster on screen, so a page drawn for a hospital of another roster - the roster the export
 * sheet can pick without leaving the screen - found no track under it and printed the hospital alone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TracksAcrossRostersTest {

    /** Roster 1 holds hospital 0; roster 2 holds hospital 2 with its track 3. Roster 1 is the one on screen. */
    private static MainActivity twoRosters() {
        MainActivity a = Beta1CountingTest.install("0,2,3");
        a.sp.edit()
                .putString("hrs0", "1").putInt("hr0", 1)
                .putString("hrs2", "2").putInt("hr2", 2)
                .putString("hrs3", "2").putInt("hr3", 2).putInt("hp3", 2).putString("tn3", "تاني")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void aTrackOfAnotherRostersHospitalIsFoundUnderIt() {
        MainActivity a = twoRosters();
        assertEquals("roster 1 is the one on screen", 1, a.activeRoster());
        assertFalse("hospital 0 is on this roster", a.tracksOf(0).size() > 0);
        // the hospital of the other roster keeps its track, which is what a page drawn for it needs
        assertEquals("the other roster's track is found under its hospital",
                Arrays.asList(3), a.tracksOf(2));
        assertEquals("and the track itself has none under it", 0, a.tracksOf(3).size());
    }

    @Test public void theRosterOnScreenStillCountsItsOwnRecordsOnly() {
        MainActivity a = twoRosters();
        assertEquals("one record on screen", Arrays.asList(0), a.hids());
        assertEquals("so the figures of this roster walk it alone", Arrays.asList(0), a.records());
        assertTrue("and the other roster's track is not in it", !a.records().contains(3));
    }
}
