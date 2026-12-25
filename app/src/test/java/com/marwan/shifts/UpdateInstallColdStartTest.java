package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.content.Intent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The cold start from the ready notification.
 *
 * He asked for the app to fetch the update itself; the notification that says it is ready opens the installer. That
 * path is a cold start, and a cold start is an onCreate: the update file was deleted there before onResume could hand
 * it to the installer, so tapping the notification cancelled the install silently.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdateInstallColdStartTest {

    private static final String TAG = "v5.0.0-beta8";

    private File ready;

    @Before public void fresh() throws Exception {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        ready = Sync.readyFile(RuntimeEnvironment.getApplication());
        ready.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(ready)) { o.write(new byte[]{1, 2, 3, 4}); }
        // a day and an hour old: the export folder's own clean-up deletes anything past a day, and it used to take this
        // file with it. The age is what makes this test able to catch that (Gemini on b4f665b, 25 December).
        assertTrue("the file is aged past the clean-up's day", ready.setLastModified(System.currentTimeMillis() - 90000000L));
        RuntimeEnvironment.getApplication().getSharedPreferences("shifts", 0).edit()
                .putString(Sync.A_READY, ready.getAbsolutePath())
                .putString(Sync.A_READY_TAG, TAG).commit();
    }

    /** The notification's own start: the file has to still be there when onResume looks for it. */
    @Test public void aColdStartFromTheNotificationKeepsTheFile() {
        Intent in = new Intent(RuntimeEnvironment.getApplication(), MainActivity.class)
                .putExtra("install_ready", true);
        Robolectric.buildActivity(MainActivity.class, in).setup();
        assertTrue("the file the notification was about is still on the phone", ready.isFile());
    }

    /**
     * An ordinary start of the build that carries the file: the phone was updated after it arrived, so it is spent.
     *
     * Robolectric reports lastUpdateTime as zero, so this case used to sit behind an assume and was skipped without
     * anyone noticing - it looked green and covered nothing (parent, 25 December). The rule now takes the install
     * time from its caller, and the case runs.
     */
    @Test public void anOrdinaryStartDropsAFileThePhoneHasAlreadyInstalled() {
        long installedAfter = ready.lastModified() + 60000L;
        Sync.dropSpentUpdate(RuntimeEnvironment.getApplication(), false, installedAfter);
        assertTrue("the file the running build already carries is gone", !ready.isFile());
    }

    /** An ordinary start with a fresh download waiting: nothing is waiting on an install, so it stays. */
    @Test public void anOrdinaryStartKeepsAFreshFile() {
        Sync.dropSpentUpdate(RuntimeEnvironment.getApplication(), false);
        assertTrue("a fresh download is not thrown away", ready.isFile());
    }
}
