package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The coverage line decides with the effective roster - the roster less the leave he has to make up - and prints the
 * plain roster. With a deducted leave the sentence therefore contradicts itself: fifteen against a target of fifteen,
 * said to be short by one, and neither figure is the fourteen the app is actually comparing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CoverageDeductedLineTest {

    @Test public void aDeductedLeaveIsNotPrintedAsTheWholeRoster() {
        Loc.attach(org.robolectric.RuntimeEnvironment.getApplication());
        Attendance at = new Attendance(10, 15, TargetCount.of(15, 1), 1);
        String line = DataLayer.coverageLine(at);
        assertTrue("the roster the line compares is the one with the leave off it, 14: " + line,
                line.contains(DataLayer.unitNum(at.effectiveRoster())));
    }
}
