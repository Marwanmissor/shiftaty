package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Moving a track's notes does not clash with the other layer's notes on the same day.
 *
 * moveHospital compares the source's notes with the target's before it moves anything, and the query joined them on
 * date and kind but not on layer: a plan note for the place and an actual note for the track on the same day and kind
 * were read as a clash, and the move was refused for a collision that was not there (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MoveAcrossLayersTest {

    @Test public void aNoteOnTheOtherLayerIsNotAClash() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        int t = a.addTrack(0);
        a.db().setNote("d", "2026-12-15", 1, 0, "actual, at the place");
        a.db().setNote("r", "2026-12-15", 1, t, "plan, at the track");

        assertNull("the two notes are on different layers, so the move has nothing to clash with",
                a.db().moveHospital(t, 0));
        assertEquals("the actual note stays at the place", "actual, at the place",
                a.db().getNote("d", "2026-12-15", 1, 0));
        assertEquals("and the plan note comes with the track", "plan, at the track",
                a.db().getNote("r", "2026-12-15", 1, 0));
    }

    @Test public void aNoteOnTheSameLayerIsStillAClash() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        int t = a.addTrack(0);
        a.db().setNote("r", "2026-12-15", 1, 0, "plan, at the place");
        a.db().setNote("r", "2026-12-15", 1, t, "plan, at the track");
        assertEquals("same layer, same day and kind: the move is refused", "2026-12-15", a.db().moveHospital(t, 0));
    }
}
