package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A leave on a shift belongs to the hospital it was taken from, so the leave balance of the roster on screen counted
 * the leaves of every roster: a leave taken in another roster raised the used figure of the one he was looking at (the
 * sealed plan, PATCH 3.6). A plain leave day names no hospital and is the day's own state, so it stays.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeaveRosterScopeTest {

    @Test public void onlyTheRosterOnScreenCounts() {
        RosterDb db = RosterDb.get(org.robolectric.RuntimeEnvironment.getApplication());
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        db = RosterDb.get(org.robolectric.RuntimeEnvironment.getApplication());
        // a shift taken as leave at hospital 0, and one at hospital 1, both in the actual layer
        db.editDay("d", "2026-03-04", raw -> ShiftStore.encode(Arrays.asList(new int[]{0, 0, ShiftStore.ST_LEAVE})));
        db.editDay("d", "2026-03-05", raw -> ShiftStore.encode(Arrays.asList(new int[]{0, 1, ShiftStore.ST_LEAVE})));
        // a plain leave day: an off day carrying the leave mark, which belongs to no hospital
        db.editDay("d", "2026-03-06", raw -> ShiftStore.encode(Arrays.asList(new int[]{3, 0, ShiftStore.ST_LEAVE})));

        List<String> mine = db.leaveDates(2026, Arrays.asList(0));
        assertTrue("the leave at this roster's hospital counts: " + mine, mine.contains("2026-03-04"));
        assertFalse("the leave at another roster's hospital does not: " + mine, mine.contains("2026-03-05"));
        assertTrue("and a plain leave day always counts: " + mine, mine.contains("2026-03-06"));
        assertEquals("three dates for the whole phone, two for this roster", 3, db.leaveDates(2026).size());
    }
}
