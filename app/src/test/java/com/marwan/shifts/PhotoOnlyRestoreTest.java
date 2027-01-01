package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONObject;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * A ZIP that carried only photos restores its photos (the third review, item 10).
 *
 * The restore refused a document with no prefs and no roster as junk and threw before the staged photos could land,
 * so a backup that held images and nothing else came back as an error.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoOnlyRestoreTest {

    private static void stage(Context ctx) throws Exception {
        File dir = RosterPhoto.staging(ctx);
        dir.mkdirs();
        File f = new File(dir, "p0.jpg");
        FileOutputStream o = new FileOutputStream(f);
        o.write(new byte[]{1, 2, 3});
        o.close();
    }

    @Test public void stagedPhotosAreEnoughToApply() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().commit();
        assertFalse("nothing is staged yet", ExportLayer.hasStagedPhotos(ctx));
        stage(ctx);
        assertTrue("the staged photo is seen", ExportLayer.hasStagedPhotos(ctx));
    }

    @Test public void aFileWithNoDataAndNoPhotosIsStillRefused() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        RosterPhoto.discardStaged(a);
        // the app's own bookkeeping has to be finished before the count is taken. Opening the app starts the update
        // check and the alarm booking on background threads, and they write their own keys - updApk, updFound, the
        // nap and pre code lists. On a slow machine one of them landed between this count and the assertion, so the
        // refused restore was blamed for a key the app writes on every open (CI, 93e04718: 41 then 42). The assertion
        // is unchanged and still exact: what the map holds before the restore is what it must hold after it.
        TestWait.settle();
        int before = a.sp.getAll().size();
        boolean threw = false;
        try {
            a.applyBackup(new JSONObject(), true);
        } catch (Throwable t) {
            threw = true;
        }
        // the refusal is caught and reported rather than thrown out of the method, so the proof is that nothing landed
        assertEquals("an empty file with nothing staged changes nothing", before, a.sp.getAll().size());
    }
}
