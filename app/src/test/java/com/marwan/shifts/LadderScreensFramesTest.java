package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;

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

    /**
     * One real assertion, and the one the calendar picture exists to prove: a cell for every day of the period. Without
     * it this class drew three screens and could not say no to any of them (his decision, 1 January).
     */
    @Test public void theCalendarDrawsEveryDayOfThePeriod() {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        a.tab = 1;      // the calendar tab: the one the frames above are taken of
        a.render();
        int days = 0;
        for (Calendar c = DataLayer.dayCursor(a.periodStart()), e = DataLayer.dayCursor(a.periodEnd());
             !c.after(e); c.add(Calendar.DAY_OF_MONTH, 1)) days++;
        assertEquals("one cell per day of the period", days, a.cellViews.size());
    }
}
