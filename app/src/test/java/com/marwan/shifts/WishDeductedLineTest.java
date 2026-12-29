package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The wishes line prints the roster it compares with the target, and it decided with the effective roster while it
 * printed the plain one: fifteen of fifteen above «ناقصك ١». One rule on every surface that shows a roster against a
 * target - the figure printed is the figure the branch was taken on.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WishDeductedLineTest {

    @Test public void theSetupPaceLinePrintsTheSameFigure() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        Loc.attach(org.robolectric.RuntimeEnvironment.getApplication());
        Attendance at = new Attendance(10, 15, TargetCount.of(15, 1), 1);
        String line = new SetupScreen(a).paceLine(at, new int[]{4, 20});
        assertTrue("the setup's pace line prints the effective roster, 14: " + line,
                line.contains(DataLayer.numLoc(Math.round(at.effectiveRoster()))));
    }

    @Test public void aDeductedLeaveIsOffTheFigureTheLinePrints() {
        Loc.attach(org.robolectric.RuntimeEnvironment.getApplication());
        Attendance at = new Attendance(10, 15, TargetCount.of(15, 1), 1);
        String line = DataLayer.wishLine(at);
        assertTrue("the wishes line prints the effective roster, 14: " + line,
                line.contains(DataLayer.unitNum(at.effectiveRoster())));
    }
}
