package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The build says which build it is (reviewer M12).
 *
 * Thirty-one commits later the version was still 78 and 5.0.0-beta2, so testers could not tell two builds apart and
 * the update notice had nothing to compare.
 *
 * The code is what the update check and the installer compare, so it only ever moves up: beta23 was 101, and a build
 * at or under it does not install over the phones that hold it. The name left the beta line on 1 January 2027, when he
 * named the release 5.0.0.
 */
public class VersionBumpTest {

    @Test public void theBuildCarriesItsOwnNumber() {
        assertTrue("the code is past beta23's 101: " + BuildConfig.VERSION_CODE, BuildConfig.VERSION_CODE > 101);
        assertTrue("the phones on beta23 are offered this build: " + BuildConfig.VERSION_NAME,
                Version.newer(BuildConfig.VERSION_NAME, "5.0.0-beta23"));
    }
}
