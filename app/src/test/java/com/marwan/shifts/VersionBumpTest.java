package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The build says which build it is (reviewer M12).
 *
 * Thirty-one commits later the version was still 78 and 5.0.0-beta2, so testers could not tell two builds apart and
 * the update notice had nothing to compare. It moves one step per build and never wears a release-looking number.
 */
public class VersionBumpTest {

    @Test public void theBuildCarriesItsOwnNumber() {
        assertTrue("the code has moved past 78: " + BuildConfig.VERSION_CODE, BuildConfig.VERSION_CODE >= 79);
        assertTrue("and the name is a beta: " + BuildConfig.VERSION_NAME, BuildConfig.VERSION_NAME.startsWith("5.0.0-beta"));
        assertFalse("never a plain release number", "5.0.0".equals(BuildConfig.VERSION_NAME));
        assertEquals("beta3 is the step this build takes", "5.0.0-beta3", BuildConfig.VERSION_NAME);
    }
}
