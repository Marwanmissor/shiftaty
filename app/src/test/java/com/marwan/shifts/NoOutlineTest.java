package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * No outline anywhere (his voice note of 24 December, and again from his phone on build 79).
 *
 * The switch is UiKit.OUTLINES, and the helpers that draw a control, a chip and a card all ask it. The two glass
 * drawables behind the calendar's day cells, its date bar and its chips did not: they draw their own rim with a
 * stroke of their own, which is why the borders were still on his screen after the pass. This measures the rim
 * rather than reading the code: the outermost pixel of a drawn surface is compared with the one a few pixels in.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NoOutlineTest {

    @Before public void theme() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
    }

    private static Bitmap draw(android.graphics.drawable.Drawable d, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF7F7F7F);
        d.setBounds(0, 0, size, size);
        d.draw(c);
        return b;
    }

    private static int lum(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
        return (r * 2126 + g * 7152 + bl * 722) / 10000;
    }

    /**
     * The rim a surface drew was a 1dp stroke of near-white along the very edge, so the boundary read lighter than
     * the fill under it. Without it the boundary blends into the grey behind the shape, which is darker, never
     * lighter: that is the signature this reads.
     */
    @Test public void aSurfaceDrawsNoRim() {
        Bitmap b = draw(Glass.faint(16), 120);
        int edge = lum(b.getPixel(60, 1)), inside = lum(b.getPixel(60, 6));
        assertTrue("a surface has no rim: edge " + edge + " against " + inside + " inside",
                edge <= inside + 6);
    }

    @Test public void anAccentFillDrawsNoRim() {
        Bitmap b = draw(Glass.accent(16, 0xFF2E7D5B), 120);
        int edge = lum(b.getPixel(60, 1)), inside = lum(b.getPixel(60, 6));
        assertTrue("an accent fill has no rim: edge " + edge + " against " + inside + " inside",
                edge <= inside + 6);
    }
}
