package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * The card's Install button on a file already downloaded. Android refuses to hand a package to the installer without
 * the install grant, and the installer then sits there doing nothing; the download path asked for the grant, the path
 * that installs the downloaded file did not, so a phone whose grant was taken back had a dead button.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class InstallPermissionTest {

    @Test public void theRuleIsOneRule() {
        assertTrue("26 and up with the grant missing needs the step", Sync.needsInstallPermission(26, false));
        assertTrue("34 too", Sync.needsInstallPermission(34, false));
        assertFalse("with the grant there is nothing to ask", Sync.needsInstallPermission(34, true));
        assertFalse("an old Android has no such grant", Sync.needsInstallPermission(25, false));
    }

    @Test public void withoutTheGrantTheInstallerIsNotFired() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        File apk = new File(a.getCacheDir(), "shiftaty-update.apk");
        assertFalse("nothing is installed without the grant", Sync.install(a, apk));
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertTrue("and the switch he has to turn on is opened instead: " + started,
                started != null && android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES.equals(started.getAction()));
        assertEquals("the package installer is not opened", null, Shadows.shadowOf(a).getNextStartedActivity());
    }
}
