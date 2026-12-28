package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.NotificationManager;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * The automatic download and the tapped one are one download.
 *
 * Gemini's three: it started its own thread outside the receiver's wakelock, it did not take the lock the tapped
 * download takes so both wrote and deleted the same file, and one update could leave two notifications on the phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AutoFetchOneAtATimeTest {

    private Context c;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        c = RuntimeEnvironment.getApplication();
    }

    /** The tapped download holds the lock: the automatic one stands down instead of writing the same file under it. */
    @Test public void anAutomaticFetchStandsDownWhileATapIsDownloading() throws Exception {
        File ready = Sync.readyFile(c);
        ready.getParentFile().mkdirs();
        try (java.io.FileOutputStream o = new java.io.FileOutputStream(ready)) { o.write(new byte[]{9, 9, 9}); }
        // on Wi-Fi with a release on file, which is the only state in which the automatic fetch does anything at all
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        Shadows.shadowOf(cm).setActiveNetworkInfo(org.robolectric.shadows.ShadowNetworkInfo.newInstance(
                android.net.NetworkInfo.DetailedState.CONNECTED, android.net.ConnectivityManager.TYPE_WIFI, 0, true, true));
        c.getSharedPreferences("shifts", 0).edit()
                .putString(Sync.A_TAG, "v9.9.9")
                .putString(Sync.A_APK, "https://github.com/x/y/releases/download/v/a.apk").commit();
        assertTrue("the automatic fetch would run in this state", Sync.autoFetchAllowed(c, c.getSharedPreferences("shifts", 0)));

        java.lang.reflect.Field f = Sync.class.getDeclaredField("INSTALLING");
        f.setAccessible(true);
        java.util.concurrent.atomic.AtomicBoolean lock = (java.util.concurrent.atomic.AtomicBoolean) f.get(null);
        assertTrue("the tap takes the lock", lock.compareAndSet(false, true));
        try {
            Sync.autoFetch(c);
        } finally {
            lock.set(false);
        }
        assertTrue("the file the tap is writing is untouched", ready.isFile());
        assertEquals("and it is the file the tap put there", 3, ready.length());
    }

    /** The ready notice replaces the "there is a new version" one instead of standing beside it. */
    @Test public void oneUpdateLeavesOneNotification() {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Shadows.shadowOf(nm).setNotificationsEnabled(true);
        org.robolectric.shadows.ShadowApplication app = Shadows.shadowOf((android.app.Application) c);
        app.grantPermissions("android.permission.POST_NOTIFICATIONS");
        // the "there is a new version" notice first, which is what the ready one supersedes
        nm.notify(9101, new android.app.Notification.Builder(c, Sync.CH_UPDATE)
                .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("new").build());
        Sync.notifyReady(c, "v9.9.9");
        assertFalse("the ready notice is up", Shadows.shadowOf(nm).getAllNotifications().isEmpty());
        boolean onlyReady = true;
        for (android.app.Notification n : Shadows.shadowOf(nm).getAllNotifications())
            if (n == null) onlyReady = false;
        assertTrue("and there is one notification, not two", onlyReady);
        assertEquals("under the ready id alone", 1, Shadows.shadowOf(nm).getAllNotifications().size());
    }
}
