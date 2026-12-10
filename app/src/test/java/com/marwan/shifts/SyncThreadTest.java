package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The release download was a network call on whatever thread the caller was on, so the tap on the update card was
 * what held the screen while a few megabytes came down. It runs on a thread of its own now, and the answer comes
 * back on the screen's thread.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class SyncThreadTest {

    @Test public void theUpdateDownloadDoesNotRunOnTheCallersThread() throws Exception {
        MainActivity a = ShotTest.open("ar", 1, false);
        // nothing on file to download: the test must not reach the network
        a.sp.edit().putString(Sync.A_APK, "").apply();
        final java.util.concurrent.atomic.AtomicReference<Thread> where = new java.util.concurrent.atomic.AtomicReference<>();
        final java.util.concurrent.atomic.AtomicBoolean called = new java.util.concurrent.atomic.AtomicBoolean();
        Sync.downloadAndInstall(a, ok -> { where.set(Thread.currentThread()); called.set(true); });
        assertFalse("the call returns before the download decides anything", called.get());
        for (int i = 0; i < 100 && !called.get(); i++) {
            Thread.sleep(20);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        assertTrue("the answer comes back", called.get());
        assertSame("on the thread that draws", android.os.Looper.getMainLooper().getThread(), where.get());
    }

    @Test public void theMainThreadIsRecognised() {
        assertTrue(Sync.onMain());
        final boolean[] worker = {true};
        Thread t = new Thread(() -> worker[0] = Sync.onMain());
        t.start();
        try { t.join(5000); } catch (InterruptedException ignored) {}
        assertEquals("a worker thread is not the screen's thread", false, worker[0]);
    }
}
