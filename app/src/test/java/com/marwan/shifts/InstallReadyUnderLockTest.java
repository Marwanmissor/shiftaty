package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The install from the ready notification waits for the lock.
 *
 * Android's installer and its install-permission screen are windows of their own, so opening them from onResume put
 * them on top of the lock cover he had not passed yet (Gemini on 03c92bb). The install is handed to the unlock now,
 * the way every other question is.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class InstallReadyUnderLockTest {

    MainActivity a;

    @Before public void ready() throws Exception {
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        File f = Sync.readyFile(a);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[4096]); }
        a.sp.edit().putString(Sync.A_READY, f.getAbsolutePath())
                .putString(Sync.A_READY_TAG, "v99.0.0").putBoolean(AppLock.ON, true).commit();
        a.setIntent(new Intent().putExtra("install_ready", true));
        Shadows.shadowOf(a).clearNextStartedActivities();
    }

    @Test public void theInstallerWaitsForTheCoverToComeDown() {
        a.lock.show();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("the cover is up", a.lock.showing());
        a.installReadyWhenUnlocked();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNull("nothing was opened over the lock", Shadows.shadowOf(a).getNextStartedActivity());
        // and once he is in, it happens
        a.lock.hide();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        Intent in = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("the installer opens after the unlock", in);
        assertNotNull("on the checked file", in.getData());
    }

    @Test public void withTheCoverDownItOpensAtOnce() {
        assertTrue("the lock is on but not showing", !a.lock.showing());
        a.installReadyWhenUnlocked();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNotNull("nothing to wait for", Shadows.shadowOf(a).getNextStartedActivity());
    }
}
