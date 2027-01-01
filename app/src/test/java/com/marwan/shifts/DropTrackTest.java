package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Turning the second record's switch off, on a hospital that sits in more than one roster.
 *
 * A second record is made inside its parent's rosters, so a track under a hospital that sits in two rosters sits in
 * two rosters itself. The Save handler moved the track's days into the parent and then asked for the hospital delete,
 * which refuses anything shared (D6) and says nothing: the track stayed in the list, empty, and the switch was back on
 * the next time the page was opened. The track is the parent's own record, not a hospital, so taking it away crosses
 * no roster boundary.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DropTrackTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putString("hrs0", "1,2").putString("hrs1", "1").putInt("roster", 1).commit();
        a.hidsC = null;
    }

    @After public void real() { TestClock.real(); Sync.OFF = false; }

    @Test public void aTrackUnderASharedHospitalGoesWhenItsSwitchGoesOff() {
        int track = a.addTrack(0);
        assertTrue("the fixture made a second record", track >= 0);
        assertEquals("and it sits in its parent's two rosters", 2, a.rostersOf(track).size());
        assertTrue("the track is taken away", a.deleteTrack(track));
        assertFalse("and is no longer a record", a.allHids().contains(track));
        assertEquals("while the hospital it sat under stays", "مستشفى أ", a.sp.getString("h0", ""));
    }
}
