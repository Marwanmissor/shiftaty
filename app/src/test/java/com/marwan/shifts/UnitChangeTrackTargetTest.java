package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding: setUnit froze the parent hospital's hours targets and then wrote the new unit for every record of
 * the place, the track included, without freezing the track's own target. A track target stored in hours was then
 * re-read through the new unit: 204 hours at 12 became 8.5 at 24 instead of 17.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UnitChangeTrackTargetTest {

    @Test public void aTracksOwnTargetIsFrozenBeforeTheUnitChanges() {
        MainActivity a = AbsentPayTest.app();
        a.sp.edit().putInt("htu_0", 12).commit();
        int t = a.addTrack(0);
        assertTrue("the track was added", t >= 0);
        String pk = MainActivity.key(a.periodStart());
        // the track's own target, stored in hours the way an older install stored it
        a.sp.edit().putInt("ht_" + t + "_" + pk, 204).putInt("htl_" + t, 204).commit();
        a.setUnit(0, 24);
        assertEquals("the place is on the new unit", 24, a.unitOf(t));
        String frozen = a.sp.getString("hs_" + t + "_" + pk, "");
        assertEquals("the track's target became the count it showed at 12", TargetCount.ofHours(204, 12).store(), frozen);
        assertFalse("and the hours are gone", a.sp.contains("ht_" + t + "_" + pk));
        assertEquals("204 hours at 12 is 17 shifts", "17/1", frozen);
    }
}
