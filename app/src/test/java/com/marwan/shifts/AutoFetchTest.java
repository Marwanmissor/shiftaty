package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import java.io.File;
import java.io.FileOutputStream;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowConnectivityManager;

/**
 * The automatic download never spends his mobile data and never fetches the same build twice. It runs only on Wi-Fi,
 * only when the check found a release, and only while that release is not already down and checked on the phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AutoFetchTest {

    Context app;
    ShadowConnectivityManager scm;

    @Before public void fresh() {
        RosterDb.reset();
        app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().commit();
        scm = Shadows.shadowOf((ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE));
        net(ConnectivityManager.TYPE_WIFI);
    }

    void net(int type) {
        NetworkInfo ni = org.robolectric.shadows.ShadowNetworkInfo.newInstance(
                NetworkInfo.DetailedState.CONNECTED, type, 0, true, true);
        scm.setActiveNetworkInfo(ni);
    }

    void found(String tag) {
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .putString(Sync.A_TAG, tag).putString(Sync.A_APK, "https://github.com/x/y/releases/download/v/a.apk").commit();
    }

    @Test public void nothingIsFetchedWhenTheCheckFoundNothing() {
        assertFalse("no release on file, nothing to fetch", Sync.autoFetchAllowed(app, app.getSharedPreferences("shifts", Context.MODE_PRIVATE)));
    }

    @Test public void aFoundReleaseIsFetchedOnWifi() {
        found("v5.0.0-beta6");
        assertTrue("on Wi-Fi the file comes down on its own",
                Sync.autoFetchAllowed(app, app.getSharedPreferences("shifts", Context.MODE_PRIVATE)));
    }

    @Test public void nothingIsFetchedOnMobileData() {
        found("v5.0.0-beta6");
        net(ConnectivityManager.TYPE_MOBILE);
        assertFalse("his data is never spent on a download he did not ask for",
                Sync.autoFetchAllowed(app, app.getSharedPreferences("shifts", Context.MODE_PRIVATE)));
    }

    @Test public void theReadyNoteIsPostedAndCanBeTakenAway() {
        Shadows.shadowOf((android.app.Application) app)
                .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        android.app.NotificationManager nm =
                (android.app.NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        org.robolectric.shadows.ShadowNotificationManager snm = Shadows.shadowOf(nm);
        Sync.notifyReady(app, "v5.0.0-beta6");
        assertTrue("the ready note is on the phone", snm.getNotification(Sync.READY_ID) != null);
        Sync.clearReady(app);
        assertTrue("and it is gone when the file it points at is gone", snm.getNotification(Sync.READY_ID) == null);
    }

    @Test public void aBuildAlreadyOnThePhoneIsNotFetchedAgain() throws Exception {
        found("v5.0.0-beta6");
        File f = Sync.readyFile(app);
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[]{1, 2, 3}); }
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .putString(Sync.A_READY_TAG, "v5.0.0-beta6").commit();
        assertFalse("already down and checked: it is not announced or fetched again",
                Sync.autoFetchAllowed(app, app.getSharedPreferences("shifts", Context.MODE_PRIVATE)));
        f.delete();
    }
}
