package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Looper;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The update path short of the install itself: what counts as an update, what a downloaded file has to be before the
 * installer is opened, what a broken download leaves behind, and what the clean-up touches.
 *
 * The install itself cannot be proven here: it needs a newer release on GitHub for the app to see, and there is none
 * and will be none until he says so. These tests prove the decisions around it, not the install.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdatePathTest {

    private MainActivity open() {
        Sync.OFF = true;
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    /** A package as the installer would read it: the fields the guard looks at, and nothing else. */
    private static PackageInfo archive(String pkg, long version) {
        PackageInfo pi = new PackageInfo();
        pi.packageName = pkg;
        pi.versionCode = (int) version;
        pi.setLongVersionCode(version);
        return pi;
    }

    @Test public void theRunningVersionIsNotAnUpdateAndTheOneAboveItIs() {
        Update.Info same = Update.parse("{\"tag_name\":\"v5.1.0\"}");
        assertFalse("the version running is not an update", Update.isNewer(same, "5.1.0"));
        assertFalse("and neither is an older one", Update.isNewer(same, "5.1.1"));
        assertTrue("the next one is", Update.isNewer(same, "5.0.9"));
    }

    @Test public void aFileFromAnotherAppIsRefusedBeforeTheInstallerOpens() {
        MainActivity a = open();
        assertEquals("package", Sync.refusal(a, null));
        assertEquals("package", Sync.refusal(a, archive("com.other.app", BuildConfig.VERSION_CODE + 5)));
    }

    @Test public void anOlderOrEqualBuildIsRefused() {
        MainActivity a = open();
        assertEquals("old", Sync.refusal(a, archive(a.getPackageName(), BuildConfig.VERSION_CODE)));
        assertEquals("old", Sync.refusal(a, archive(a.getPackageName(), BuildConfig.VERSION_CODE - 1)));
    }

    @Test public void aBuildWithoutOurKeyIsRefusedAndWithItIsTaken() {
        MainActivity a = open();
        // newer, right name, but it carries no certificate at all: refused at the key, never handed to the installer
        assertEquals("signer", Sync.refusal(a, archive(a.getPackageName(), BuildConfig.VERSION_CODE + 1)));

        byte[] mine = {1, 2, 3, 4};
        byte[] other = {9, 9, 9, 9};
        assertTrue("the same certificate is taken", Sync.sameCerts(new byte[][]{mine}, new byte[][]{mine}));
        assertFalse("another key is not", Sync.sameCerts(new byte[][]{mine}, new byte[][]{other}));
        assertFalse("and a file with no certificate is not", Sync.sameCerts(new byte[][]{mine}, null));
        assertFalse("nor is one where our key is missing from a set", Sync.sameCerts(new byte[][]{mine}, new byte[][]{mine, other}));
    }

    @Test public void aDownloadThatBreaksDeletesWhatItWrote() throws Exception {
        // a server that promises a whole file and hangs up a few kilobytes in: the read fails on a short body
        final java.net.ServerSocket srv = new java.net.ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread(() -> {
            try (java.net.Socket sock = srv.accept()) {
                java.io.InputStream in = sock.getInputStream();
                byte[] junk = new byte[1024];
                in.read(junk);
                java.io.OutputStream o = sock.getOutputStream();
                o.write(("HTTP/1.1 200 OK\r\nContent-Length: 1000000\r\nContent-Type: application/octet-stream\r\n\r\n")
                        .getBytes("US-ASCII"));
                o.write(new byte[4096]);
                o.flush();
            } catch (Throwable ignored) {
            } finally { try { srv.close(); } catch (Throwable ignored) {} }
        }, "half-server");
        t.start();
        try {
            Context app = RuntimeEnvironment.getApplication();
            File out = new File(app.getCacheDir(), "half.apk");
            long n = Net.download("http://127.0.0.1:" + srv.getLocalPort() + "/half.apk", out);
            assertTrue("a broken download is not a file that came down: " + n, n <= 0);
            assertFalse("and the part it wrote is gone", out.exists());
        } finally {
            try { srv.close(); } catch (Throwable ignored) {}
        }
    }

    @Test public void theUpdateFileGoesOnTheFirstLaunchAndNothingElseDoes() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        File dir = new File(app.getCacheDir(), "export");
        dir.mkdirs();
        File apk = new File(dir, "shiftaty-update.apk");
        File backup = new File(dir, "shiftaty-backup-2026-12-22.zip");
        for (File f : new File[]{apk, backup}) {
            FileOutputStream o = new FileOutputStream(f);
            o.write(new byte[1024]);
            o.close();
        }
        // a file a day old with no ready tag waiting on it is spent: the clean-up takes it, and only it. A file that
        // is still waiting to be installed is kept now, which is the cold-start fix (UpdateInstallColdStartTest)
        assertTrue("the update file is old", apk.setLastModified(System.currentTimeMillis() - 90000000L));
        open();
        assertFalse("the spent update file is deleted", apk.exists());
        assertTrue("and the backup beside it is not", backup.exists());
        backup.delete();
    }

    /** Counts the booked alarms that carry the release check's action. */
    private static int syncAlarms(Context c) {
        android.app.AlarmManager am = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        int n = 0;
        for (org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm s : Shadows.shadowOf(am).getScheduledAlarms()) {
            if (s.operation == null) continue;
            android.content.Intent in = Shadows.shadowOf(s.operation).getSavedIntent();
            if (in != null && Reminder.ACT_SYNC.equals(in.getAction())) n++;
        }
        return n;
    }

    @Test public void aPlainOpenBooksTheTwiceADayReleaseCheck() throws Exception {
        MainActivity a = open();
        for (int i = 0; i < 60 && syncAlarms(a) == 0; i++) {
            Thread.sleep(50);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
        assertEquals("the check is booked from a plain open, not only after a reboot or an update", 2, syncAlarms(a));
    }

    @Test public void theQuestionWaitsForAnotherSheetToClose() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0").commit();
        UpdateDialog.lastSheet = null;
        // whatever the start of the app left open is not part of this: the question is proven against one sheet,
        // the one this test holds open and then closes
        Dlg.dismissAll();
        AlertDialog other = new Dlg.Builder(a).setMessage("another question").setPositiveButton("ok", null).show();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        UpdateDialog.maybeShow(a);
        assertNull("it does not cover a question that is already on screen", UpdateDialog.lastSheet);
        other.dismiss();
        // the wait is a retry, so give the looper the several turns it may need rather than exactly one
        for (int i = 0; i < 10 && UpdateDialog.lastSheet == null; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1300));
        }
        assertNotNull("and it asks as soon as the screen is free", UpdateDialog.lastSheet);
    }
}
