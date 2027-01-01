package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Merging a second track into its hospital is refused for the day, not only for the day and the kind: a D on the track
 * and an N at the hospital would land as two shifts at one place on one day, and his rule refuses that day instead of
 * writing it (the sealed plan, PATCH 3.6).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MoveDayClashTest {

    static MainActivity app() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        return a;
    }

    @Test public void aDayWithAnyShiftAtBothIsAClash() {
        MainActivity a = app();
        int t = a.addTrack(0);
        a.db().editDay("d", "2026-12-15", raw -> ShiftStore.encode(java.util.Arrays.asList(new int[]{0, 0, 0})));
        a.db().editDay("d", "2026-12-15", raw -> {
            java.util.List<int[]> l = ShiftStore.parseAll(raw);
            l.add(new int[]{1, t, 0});
            return ShiftStore.encode(l);
        });
        assertEquals("the day is refused, whatever the kinds are", "2026-12-15", a.db().moveHospital(t, 0));
    }

    @Test public void twoDifferentDaysStillMove() {
        MainActivity a = app();
        int t = a.addTrack(0);
        a.db().editDay("d", "2026-12-15", raw -> ShiftStore.encode(java.util.Arrays.asList(new int[]{0, 0, 0})));
        a.db().editDay("d", "2026-12-16", raw -> ShiftStore.encode(java.util.Arrays.asList(new int[]{1, t, 0})));
        assertNull("different days have nothing to clash with", a.db().moveHospital(t, 0));
    }
}
