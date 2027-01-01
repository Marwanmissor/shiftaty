package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Which editions take their updates from the releases. The fresh build does not, by design: it is another package,
 * and the file on the release is the real app. The trial edition is a third package, and it read as an updater
 * because it is not the fresh one: it looked for a file of its own, skipped the trial and fresh assets, downloaded the
 * real app's APK, and the install guard refused it as another package - a download that could never install, every
 * day, and the same again on the next wake.
 */
public class TrialUpdateTest {

    @Test public void theTrialEditionDoesNotUpdateItself() {
        assertFalse("the trial edition would fetch a file it can never install",
                Update.selfUpdates("com.marwan.shifts.v31.trial", false));
    }

    @Test public void theFullAppStillUpdatesItself() {
        assertTrue("the app the releases carry updates itself", Update.selfUpdates("com.marwan.shifts.v31", false));
    }

    @Test public void theFreshBuildStillDoesNot() {
        assertFalse("the fresh build is another package", Update.selfUpdates("com.marwan.shifts.v31.fresh", true));
    }
}
