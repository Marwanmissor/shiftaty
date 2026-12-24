package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The page is the image, whole: at its own 654 x 960, nothing stretched and nothing cropped, on the smallest phone
 * and the largest one. This is the test that replaces the old no-ayah-under-anything gate, because the page is now
 * the Complex's printed page and the app draws nothing on it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafPageTest {

    static MainActivity app() { return ShotTest.open("ar", UiKit.THEME_LIGHT, true); }

    /** The page laid out in a box of this size, the way the reader lays it out. */
    static ImageView laidOut(MainActivity a, int wDp, int hDp) {
        FrameLayout f = MushafPage.frame(a, UiKit.skin().bg);
        ImageView v = MushafPage.image(f);
        assertNotNull("the frame holds the page", v);
        Bitmap bm = Bitmap.createBitmap(Mushaf.W, Mushaf.H, Bitmap.Config.ARGB_8888);
        v.setImageDrawable(new BitmapDrawable(a.getResources(), bm));
        int w = a.dp(wDp), h = a.dp(hDp);
        f.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        f.layout(0, 0, w, h);
        return v;
    }

    static void assertWholePage(ImageView v, String where) {
        RectF r = MushafPage.drawn(v);
        assertTrue("the page is drawn at all: " + where, r.width() > 0 && r.height() > 0);
        assertEquals("the page keeps its own ratio: " + where,
                Mushaf.W / (double) Mushaf.H, r.width() / r.height(), 0.01);
        assertTrue("nothing is cut off the sides: " + where,
                r.left >= -0.5f && r.right <= v.getWidth() + 0.5f);
        assertTrue("nothing is cut off the top or the bottom: " + where,
                r.top >= -0.5f && r.bottom <= v.getHeight() + 0.5f);
    }

    @Test public void thePageIsWholeOnTheSmallestPhone() {
        MainActivity a = app();
        assertWholePage(laidOut(a, 360, 640), "360x640");
    }

    @Test public void thePageIsWholeOnThePhoneHeHolds() {
        MainActivity a = app();
        assertWholePage(laidOut(a, 411, 891), "411x891");
    }

    @Test public void thePageIsWholeOnTheLargestScreen() {
        MainActivity a = app();
        assertWholePage(laidOut(a, 480, 1000), "480x1000");
    }

    @Test public void theFitIsTheSameArithmeticTheViewUses() {
        float[] fit = MushafPage.fit(1000, 2000, Mushaf.W, Mushaf.H);
        float s = 1000f / Mushaf.W;
        assertEquals("scaled to the width it was given", s, fit[0], 0.0001f);
        assertEquals("centred across", 0f, fit[1], 0.5f);
        assertEquals("and centred down", (2000 - Mushaf.H * s) / 2f, fit[2], 0.5f);
        assertEquals(Mushaf.W * s, fit[3], 0.5f);
        assertEquals(Mushaf.H * s, fit[4], 0.5f);
    }
}
