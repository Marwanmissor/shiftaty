package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The suite runs in his zone. CI is UTC and his phone is Cairo, and a test that counts a month or asks whether a shift
 * has begun answers differently in the two: that is the class that cost two red runs and a red main. The zone is
 * pinned in one place, the Gradle test task, and this holds that the pin is in force rather than quietly ignored.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SuiteZoneTest {

    @Test public void theSuiteRunsInCairosZone() {
        assertEquals("the test JVM's zone is pinned by the Gradle test task", "Africa/Cairo",
                java.util.TimeZone.getDefault().getID());
    }
}
