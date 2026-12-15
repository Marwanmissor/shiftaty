package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Beta 1, item 7a: one hospital can hold a second work track. The track shares the hospital's unit and colour,
 * has its own record, and a move between records never merges two shifts silently. Synthetic data only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class TrackTest {

    private MainActivity start() {
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        return ctl.get();
    }

    @Test
    public void trackAddedAfterItsHospitalAndCountsAsItsOwnRecord() {
        MainActivity a = start();
        a.sp.edit().putString("h0", "مستشفى أ").putInt("htu_0", 18).apply();
        int t = a.addTrack(0);
        assertTrue(t > 0);
        assertTrue(a.isTrack(t));
        assertEquals(0, a.parentOf(t));
        assertEquals(t, a.trackOf(0));
        assertEquals(18, a.unitOf(t));
    }

    @Test
    public void secondTrackIsRefused() {
        MainActivity a = start();
        a.sp.edit().putString("h0", "مستشفى أ").apply();
        assertTrue(a.addTrack(0) > 0);
        assertEquals(-1, a.addTrack(0));
    }

    @Test
    public void moveRefusesAClashAndChangesNothing() {
        MainActivity a = start();
        a.sp.edit().putString("h0", "مستشفى أ").apply();
        int t = a.addTrack(0);
        a.db().setNote("2026-12-15", 1, 0, "one");
        a.db().setNote("2026-12-15", 1, t, "two");
        String clash = a.db().moveHospital(t, 0);
        assertEquals("2026-12-15", clash);
        assertEquals("one", a.db().getNote("2026-12-15", 1, 0));
        assertEquals("two", a.db().getNote("2026-12-15", 1, t));
    }
}
