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

    /**
     * The false that install() returns when the grant is missing means "I asked for the grant", not "the file is not
     * ready". Two callers read it as the second and opened the browser on top of the settings screen the grant lives
     * on, so the flag is set inside install() and every caller asks it before it falls through to the page.
     */
    @Test public void theRefusalIsAnAskedGrantAndNotAFailure() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        File apk = new File(a.getCacheDir(), "shiftaty-update.apk");
        Sync.takeAskedInstall();   // whatever a class before this one left: the flag is a static and one JVM runs them all
        assertFalse("the installer is not fired", Sync.install(a, apk));
        assertTrue("the call says a grant was asked for", Sync.takeAskedInstall());
        assertFalse("and asking it spends it, so the next caller opens the page as usual", Sync.takeAskedInstall());
    }

    /** Every caller that can open the page after install() asks the flag first: the settings row and the sheet. */
    @Test public void noCallerOpensThePageOverTheGrantScreen() throws Exception {
        java.io.File dir = new java.io.File("src/main/java/com/marwan/shifts");
        for (java.io.File f : dir.listFiles()) {
            if (f == null || !f.getName().endsWith(".java")) continue;
            String src = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8");
            for (String line : src.split("\n")) {
                if (!line.contains("Sync.install(") || !line.contains("Sync.openPage(")) continue;
                assertTrue(f.getName() + " opens the page after install() without asking the flag: " + line.trim(),
                        line.contains("takeAskedInstall()"));
            }
        }
    }
}
