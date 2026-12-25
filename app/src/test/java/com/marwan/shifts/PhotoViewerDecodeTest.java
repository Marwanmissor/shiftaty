package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The photo viewer decoded the whole file on the main thread inside the tap handler: a 12 megapixel photo is about
 * 48 MB decoded, which froze the screen and could run a small phone out of memory. It now decodes at a sample size on
 * a background thread and opens the viewer when the bitmap is ready.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoViewerDecodeTest {

    /** A 3000 by 2000 photo: 6 megapixels, about 24 MB decoded whole. */
    private File bigPhoto(MainActivity a) throws Exception {
        Bitmap big = Bitmap.createBitmap(3000, 2000, Bitmap.Config.ARGB_8888);
        File f = new File(a.getCacheDir(), "big-roster.jpg");
        try (FileOutputStream os = new FileOutputStream(f)) { big.compress(Bitmap.CompressFormat.JPEG, 85, os); }
        big.recycle();
        return f;
    }

    private static ImageView findImage(View v) {
        if (v instanceof ImageView && ((ImageView) v).getDrawable() != null) return (ImageView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ImageView r = findImage(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void aBigPhotoIsSampledAndTheViewerStillOpens() throws Exception {
        MainActivity a = AbsentPayTest.app();
        File f = bigPhoto(a);
        PhotoViewer.show(a, 0, "2026-12", f);
        // the decode is on its own thread; give it its moment, then let the main looper deliver the open
        ImageView iv = null;
        for (int i = 0; i < 100 && iv == null; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            android.app.Dialog open = Dlg.lastShown();
            if (open != null) iv = findImage(open.getWindow().getDecorView());
            if (iv == null) Thread.sleep(50);
        }
        assertNotNull("the viewer opened with the photo in it", iv);
        Bitmap shown = ((android.graphics.drawable.BitmapDrawable) iv.getDrawable()).getBitmap();
        // the viewer decodes at twice the glass so a zoom into the small print still has pixels, and never above
        // the cap the saver uses: the bound is that rule, not the whole file
        int glass = Math.max(a.getResources().getDisplayMetrics().widthPixels,
                a.getResources().getDisplayMetrics().heightPixels);
        assertTrue("no larger than twice the glass, and never above the saver's cap: " + shown.getWidth(),
                shown.getWidth() <= Math.min(RosterPhoto.MAX_SIDE, Math.max(480, glass) * 2));
    }

    @Test public void theDecodeItselfIsSampled() throws Exception {
        MainActivity a = AbsentPayTest.app();
        File f = bigPhoto(a);
        Bitmap bm = PhotoViewer.decodeSampled(f, 1080);
        assertNotNull("the file decodes", bm);
        assertTrue("and comes back sampled down for a 1080 wide glass, not whole: " + bm.getWidth(), bm.getWidth() < 3000);
        assertTrue("at most twice the side asked for: " + bm.getWidth(), bm.getWidth() <= 2160);
    }
}
