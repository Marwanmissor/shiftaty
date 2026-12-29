package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The card is one flat surface (the sealed plan's flat pass on Glass.Surface): a single colour from top to bottom, no
 * gloss over it, and no rim of its own. The check is the drawn pixel, not the code: the top of the card and its foot
 * have to be the same colour, and the edge has to be the fill rather than a lit line.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FlatSurfaceTest {

    private static MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private static Bitmap draw(android.graphics.drawable.Drawable d, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF7F7F7F);
        d.setBounds(0, 0, w, h);
        d.draw(c);
        return b;
    }

    @Test public void theCardIsOneColourFromTopToBottom() {
        MainActivity a = activity();
        UiKit.applyTheme(a, UiKit.THEME_AMOLED);
        Bitmap b = draw(new Glass.Surface(a.dp(20), a.sk().cyan, 0.5f), 400, 600);
        int top = b.getPixel(200, 12), foot = b.getPixel(200, 588);
        assertEquals("the card's top and its foot are the same colour: " + Integer.toHexString(top)
                + " against " + Integer.toHexString(foot), top, foot);
    }

    @Test public void theCardDrawsNoRimOfItsOwn() {
        MainActivity a = activity();
        UiKit.LAYOUT = 0;                       // a look whose row asks for no border
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        assertEquals("this look has no guard border", 0, UiKit.guardBorderDp());
        Bitmap b = draw(new Glass.Surface(a.dp(20), a.sk().cyan, 0.5f), 400, 600);
        // the very edge of the card and a few pixels inside it are the same fill: no lit line was painted on it
        int edge = b.getPixel(200, 4), inside = b.getPixel(200, 12);
        assertEquals("the edge is the fill, not a rim: " + Integer.toHexString(edge) + " against "
                + Integer.toHexString(inside), inside, edge);
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void aLightLookDrawsAnOpaqueCard() throws Exception {
        MainActivity a = activity();
        // a light family, day side, written before the activity is built the way the picker writes it
        MainActivity b = ShotTest.openLook("ar", 2, 0);   // زمردي, day
        assertTrue("this is the day side", UiKit.LIGHT);
        Bitmap img = draw(new Glass.Surface(b.dp(20), b.sk().cyan, 0.5f), 400, 600);
        int p = img.getPixel(200, 300);
        assertEquals("a card on a light look is the card colour itself", b.sk().card | 0xFF000000, p | 0xFF000000);
        assertEquals("and it is opaque: nothing behind it tints it", 0xFF, (p >>> 24));
        ThemeShotsTest.shot(b, "flat-light-card");
    }
}
