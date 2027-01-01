package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The update has three states and they are decided from the phone, not from a flag.
 *
 * He downloaded beta12, the card went to «سطب», he closed the app and reopened it, and the sheet asked him to
 * download the same release again: the sheet decided from a stored "a newer release was found" flag while the card
 * decided from the file (his report, 26 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdaterStateTest {

    static MainActivity open() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        return a;
    }

    /** A release on offer, and its file downloaded the way the tapped path leaves it. */
    static File ready(MainActivity a, String tag) throws Exception {
        File f = Sync.readyFile(a);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[4096]); }
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, tag)
                .putString(Sync.A_READY_TAG, tag).putString(Sync.A_APK, "https://github.com/a/b.apk").apply();
        return f;
    }

    @Test public void aDownloadedFileIsReadyAfterTheAppIsClosedAndOpened() throws Exception {
        MainActivity a = open();
        ready(a, "v99.0.0");
        assertEquals("downloaded and waiting", Sync.UPD_READY, Sync.state(a));

        // closed and opened again: a second activity on the same preferences and the same folder, which is what a
        // cold start is - onCreate runs its cache migrate and its spent-update clean-up before anything is drawn
        MainActivity b = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofSeconds(2));
        assertTrue("the file is still on the phone", Sync.readyFile(b).isFile());
        assertEquals("and the card still reads ready", Sync.UPD_READY, Sync.state(b));
    }

    /** The download path itself: with the file already there it installs, and the file is not touched. */
    @Test public void aReadyFileIsNotDownloadedASecondTime() throws Exception {
        MainActivity a = open();
        File f = ready(a, "v99.0.0");
        // the install grant: Android refuses to hand a package to the installer without it, and Sync.install asks
        // first - a phone that has it installs, which is what these two are about
        org.robolectric.Shadows.shadowOf(a.getPackageManager()).setCanRequestPackageInstalls(true);

        long len = f.length(), mod = f.lastModified();
        boolean opened = Sync.downloadAndInstall0(a);
        assertTrue("the installer was opened", opened);
        assertTrue("the file is still there", f.isFile());
        assertEquals("with its bytes untouched", len, f.length());
        assertEquals("and not rewritten", mod, f.lastModified());
    }

    @Test public void withoutTheFileTheReleaseIsOnlyOffered() throws Exception {
        MainActivity a = open();
        File f = ready(a, "v99.0.0");
        assertTrue(f.delete());
        assertEquals("nothing on disk means nothing to install", Sync.UPD_AVAILABLE, Sync.state(a));
    }

    @Test public void aReleaseAtOrBelowTheRunningBuildIsNoOfferAtAll() throws Exception {
        MainActivity a = open();
        ready(a, "v99.0.0");
        // the same phone with a newer build running: the offer, the file and the flags are all still there
        assertEquals("a build at or above the release is not an offer", Sync.UPD_NONE,
                Sync.state(a, a.sp, "v99.0.0", 0L));
        assertEquals("and the running version is read from the phone, not from the build it was compiled as",
                BuildConfig.VERSION_NAME, Sync.runningName(a));
    }
}
