package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;

/**
 * The photo viewer gives its bitmap back when it closes (the fourth review, item 10).
 *
 * A twelve megapixel photo stayed in memory until the next one replaced it, and a decode that landed after he had
 * left the screen opened a viewer on a finishing activity.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoViewerLifecycleTest {

    @Test public void closingTheViewerRecyclesThePhoto() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        Bitmap bm = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        assertFalse("the photo starts alive", bm.isRecycled());
        PhotoFragment holder = PhotoFragment.of(a);
        holder.show(a, 0, "2026-12", new File(a.getCacheDir(), "photo.png"), bm, 1f);
        android.app.Dialog d = ShadowDialog.getLatestDialog();
        assertTrue("the viewer opened", d != null && d.isShowing());
        assertFalse("and the photo is still on screen", bm.isRecycled());
        holder.close();
        // the dismiss listener is posted to the main looper, not called inside dismiss()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("closing it hands the photo back", bm.isRecycled());
    }
}
