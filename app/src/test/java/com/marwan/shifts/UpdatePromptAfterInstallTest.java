package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The update question, once he has taken the update.
 *
 * He updated, opened the app, and was asked about the update he had just taken once more: the record that says an
 * update is waiting was cleared on a worker thread, after the question had already been put. The running build now has
 * the last word on whether there is anything to ask, and the stale record is dropped at the start of the screen.
 *
 * And the announced note opened the release page in a browser. The ready note is the one that hands the file to the
 * installer; the announced one opens the app on the update card, with «نزّل» in front of him.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdatePromptAfterInstallTest {

    Context app;

    @Before public void fresh() {
        app = RuntimeEnvironment.getApplication();
        Sync.OFF = true;
        RosterDb.reset();
        sp().edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").commit();
    }

    static SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    /** A start with a stored answer that says an update is waiting. */
    static MainActivity start(String tag, String checkedOn) {
        sp().edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, tag).putString(Sync.A_VER, checkedOn)
                .putLong(Sync.A_AT, System.currentTimeMillis()).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.hidsC = null;
        return a;
    }

    @Test public void aStartOnABuildTheStoredAnswerWasMadeOnDropsItBeforeAsking() {
        MainActivity a = start("v" + BuildConfig.VERSION_NAME, "0.0.1");
        assertFalse("the stored answer is about another build and goes at the start",
                a.sp.getBoolean(Sync.A_FOUND, true));
        assertFalse("so nothing is asked", UpdateDialog.wanted(a));
    }

    @Test public void anOfferForTheBuildHeIsOnIsNotAnOffer() {
        MainActivity a = UpdateCardTest.open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v" + BuildConfig.VERSION_NAME).commit();
        assertFalse("the running build decides, not the record", UpdateDialog.wanted(a));
    }

    @Test public void anOfferOlderThanTheBuildHeIsOnIsNotAnOffer() {
        MainActivity a = UpdateCardTest.open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v0.0.1").commit();
        assertFalse("a release older than the running build is nothing to ask about", UpdateDialog.wanted(a));
    }

    @Test public void aRealNewerReleaseIsStillAsked() {
        MainActivity a = UpdateCardTest.open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v99.0.0").commit();
        assertTrue("and a newer one is still the question it always was", UpdateDialog.wanted(a));
    }

    @Test public void theAnnouncedNoteOpensTheUpdateCardAndNotABrowser() {
        Shadows.shadowOf((android.app.Application) app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        android.app.NotificationManager nm =
                (android.app.NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        Update.Info i = new Update.Info();
        i.tag = "v99.0.0";
        i.pageUrl = "https://github.com/Marwanmissor/shiftaty/releases/tag/v99.0.0";
        assertTrue(Sync.notifyUpdate(app, i));
        android.app.Notification n = Shadows.shadowOf(nm).getNotification(9101);
        assertNotNull("the note is on the phone", n);
        Intent in = Shadows.shadowOf(n.contentIntent).getSavedIntent();
        assertNotNull(in);
        assertEquals("it opens this app", MainActivity.class.getName(), in.getComponent().getClassName());
        assertTrue("on the update card", in.getBooleanExtra("upd_card", false));
        assertFalse("and not a browser on the release page", Intent.ACTION_VIEW.equals(in.getAction()));
    }

    @Test public void theReadyNoteStillHandsTheFileToTheInstaller() {
        Shadows.shadowOf((android.app.Application) app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        android.app.NotificationManager nm =
                (android.app.NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        Sync.notifyReady(app, "v99.0.0");
        android.app.Notification n = Shadows.shadowOf(nm).getNotification(Sync.READY_ID);
        assertNotNull(n);
        Intent in = Shadows.shadowOf(n.contentIntent).getSavedIntent();
        assertNotNull(in);
        assertTrue("the ready note is the one that installs", in.getBooleanExtra("install_ready", false));
    }
}
