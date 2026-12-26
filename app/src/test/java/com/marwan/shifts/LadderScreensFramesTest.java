package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Calendar and Statistics drawn at the ladder the app now uses, so the two screens beyond Today are looked at and not
 * only measured. Written to -Dshots.dir (default /tmp/shots).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LadderScreensFramesTest {

    @Test public void calendarAtTheNewLadder() throws Exception {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        a.tab = 2;
        EmptyStateShotTest.shot(a, "ladder-calendar");
    }

    @Test public void statisticsAtTheNewLadder() throws Exception {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        a.tab = 1;
        EmptyStateShotTest.shot(a, "ladder-stats");
    }

    @Test public void toolsAtTheNewLadder() throws Exception {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        a.tab = 3;
        EmptyStateShotTest.shot(a, "ladder-tools");
    }
}
