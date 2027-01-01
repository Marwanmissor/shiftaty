package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The file he downloaded is still on the phone when he comes back to it.
 *
 * It used to live in the cache, which the system empties whenever it wants the space: press download, leave the app,
 * come back, and the card offered a second download of the same file. It lives in the app's own folder now, and the
 * content provider that hands it to the installer looks there first, so a cache clear costs him nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdateSurvivesCacheClearTest {

    Context c;

    @Before public void fresh() {
        c = RuntimeEnvironment.getApplication();
        Sync.OFF = true;
        // the two folders this test is about, empty at the start
        wipe(Sync.readyFile(c).getParentFile());
        wipe(new File(c.getCacheDir(), "export"));
        sp().edit().clear().commit();
    }

    static SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    static void wipe(File d) {
        File[] all = d == null ? null : d.listFiles();
        if (all == null) return;
        for (File f : all) { if (f.isDirectory()) wipe(f); f.delete(); }
    }

    /** A download as the app writes one. */
    static File download(Context c) throws Exception {
        File f = Sync.readyFile(c);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[4096]); }
        return f;
    }

    @Test public void theFileIsInTheAppsOwnFolderAndNotTheCache() throws Exception {
        File f = download(c);
        assertEquals("one folder of its own, not loose in the root", "updates", f.getParentFile().getName());
        assertEquals("under the app's own folder", Store.root(c), f.getParentFile().getParentFile());
        File ext = c.getExternalFilesDir(null);
        if (ext != null) assertEquals("which is the folder a file manager can open", ext, Store.root(c));
        assertFalse("and not the cache, which the system may empty", f.getPath().startsWith(c.getCacheDir().getPath()));
    }

    @Test public void itIsStillThereAndStillInstallableAfterTheCacheIsCleared() throws Exception {
        File f = download(c);
        long len = f.length();
        wipe(c.getCacheDir());
        assertTrue("the file survived the cache being emptied", f.isFile());
        assertEquals("and it is the same file", len, f.length());
        // the provider the installer goes through finds it, and hands out the whole file
        FileProv prov = Robolectric.buildContentProvider(FileProv.class).create().get();
        Uri u = Uri.parse("content://" + c.getPackageName() + ".files/" + f.getName());
        ParcelFileDescriptor fd = prov.openFile(u, "r");
        assertNotNull("the installer can open it", fd);
        assertEquals("with every byte in it", len, fd.getStatSize());
        fd.close();
        // and the app hands it to the installer, not to a browser
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        // the grant: Sync.install asks for it first, and a phone that has it installs
        org.robolectric.Shadows.shadowOf(a.getPackageManager()).setCanRequestPackageInstalls(true);
        assertTrue(Sync.install(a, f));
        Intent in = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(in);
        assertEquals(u, in.getData());
        assertEquals("application/vnd.android.package-archive", in.getType());
    }

    @Test public void theCardOffersTheInstallWhenTheFileIsHere() throws Exception {
        download(c);
        MainActivity a = UpdateCardTest.open();
        // a release above the build running now: a file for a release at or below it is not an offer at all, so the
        // fixture names one that is, and the card still has to read the file and offer the install
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v9.9.9")
                .putString(Sync.A_READY_TAG, "v9.9.9").commit();
        java.util.List<String> b = UpdateCardTest.buttons(new SettingsScreen(a).updateCard());
        assertTrue("the install is offered: " + b, b.contains(Loc.s(R.string.upd_install_now)));
        assertFalse("and the download is not: " + b, b.contains(Loc.s(R.string.upd_download)));
    }

    @Test public void aFileForAnotherReleaseIsNotOffered() throws Exception {
        download(c);
        MainActivity a = UpdateCardTest.open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v9.9.9")
                .putString(Sync.A_READY_TAG, "v9.9.8").commit();
        java.util.List<String> b = UpdateCardTest.buttons(new SettingsScreen(a).updateCard());
        assertTrue("a file for an older release is a second download: " + b, b.contains(Loc.s(R.string.upd_download)));
        assertFalse("not an install: " + b, b.contains(Loc.s(R.string.upd_install_now)));
    }

    @Test public void onceTheBuildItCarriesIsRunningTheFileIsSpent() throws Exception {
        File f = download(c);
        MainActivity a = UpdateCardTest.open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.0.0-beta10")
                .putString(Sync.A_READY_TAG, "v5.0.0-beta10").commit();
        long arrived = f.lastModified();
        assertTrue("nothing installed since, so it is still to do", Sync.readyHere(c, arrived - 1000L));
        assertFalse("installed after it arrived, so it is spent", Sync.readyHere(c, arrived + 1000L));
        Sync.dropSpentUpdate(c, false, arrived + 1000L);
        assertFalse("and the file goes", f.isFile());
    }
}
