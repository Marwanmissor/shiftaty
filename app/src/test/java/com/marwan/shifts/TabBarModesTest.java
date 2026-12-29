package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The bar's three modes (work order 90, section 4, and the sealed plan's looks table): the surface the bar draws, and
 * the frame it takes, both come from the look. He chose the modes over his 27 December "transparent, no card" note
 * when the two were put to him, so a look that asks for DOCKED or TRANSPARENT gets the full-width bar.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TabBarModesTest {

    private static MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    /** look 0 floats its bar, look 2 docks it, look 4 draws it transparent. */
    @Test public void eachModeDrawsItsOwnSurface() {
        MainActivity a = activity();
        int[] looks = {0, 2, 4};
        LayoutSpec.NavBarMode[] want = {LayoutSpec.NavBarMode.FLOATING_FLAT, LayoutSpec.NavBarMode.DOCKED_FLAT,
                LayoutSpec.NavBarMode.TRANSPARENT_FLAT};
        for (int i = 0; i < looks.length; i++) {
            UiKit.LAYOUT = looks[i];
            UiKit.applyTheme(a, UiKit.THEME_LIGHT);
            assertEquals("look " + looks[i] + " asks for its mode", want[i], UiKit.skin().spec.nav);
            Glass.TabBar bar = new Glass.TabBar(a, new String[]{"a", "b"}, 0, pick -> { });
            assertTrue("the bar draws a surface", bar.getBackground() instanceof Glass.BarSurface);
            Glass.BarSurface s = (Glass.BarSurface) bar.getBackground();
            // the docked bar sits on the card and the floating tray is a panel of the same colour; the transparent
            // bar paints the page's ground, which is what the work order gives it
            assertEquals("look " + looks[i] + ": the fill the mode asks for",
                    want[i] == LayoutSpec.NavBarMode.TRANSPARENT_FLAT ? Glass.BarSurface.GROUND : Glass.BarSurface.CARD,
                    s.fill);
            assertEquals("look " + looks[i] + ": the hairline on the docked and the floating bar",
                    want[i] != LayoutSpec.NavBarMode.TRANSPARENT_FLAT, s.hairline);
        }
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void theFrameComesFromTheModeAndTheLooksOwnHeight() throws Exception {
        // look 8 (Drafting) floats its bar and is a ruled sheet, so the AMOLED guard leaves its bar alone; look 2
        // docks; look 4 is the transparent default. A one-panel look that floats is pinned to transparent on true
        // black by the AMOLED guard, which is a different test.
        int[][] cases = {{8, 1}, {2, 0}, {4, 0}};   // look, and whether it floats
        for (int[] c : cases) {
            // the shape is written before the activity is built, the way the picker writes it: a layout set on the
            // static alone is overwritten by the first render, which reads the saved selection
            MainActivity a = ShotTest.openShape("ar", UiKit.THEME_LIGHT, c[0]);
            ShotTest.seed(a);
            a.render();
            Glass.TabBar bar = findBar(a.getWindow().getDecorView());
            assertTrue("look " + c[0] + " has a bar", bar != null);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) bar.getLayoutParams();
            assertEquals("look " + c[0] + ": the height is the look's own nav height",
                    a.dp(UiKit.skin().spec.navHeight), lp.height);
            boolean floating = c[1] == 1;
            assertEquals("look " + c[0] + " (" + UiKit.skin().spec.nav + "): a floating bar is inset, a docked one runs the full width",
                    floating ? Math.min(a.dp(340), a.getResources().getDisplayMetrics().widthPixels - a.dp(56))
                            : android.view.ViewGroup.LayoutParams.MATCH_PARENT, lp.width);
            // the floating tray stands off the edge; the full-width modes run to it, as the work order says, because
            // each mode now paints its own surface and the labels sit well inside it (measured, 28 December)
            assertEquals("look " + c[0] + ": the floating tray stands off the bottom edge, the full-width bars do not",
                    floating ? a.insetBottom + a.dp(14) : a.insetBottom, lp.bottomMargin);
            assertEquals("look " + c[0] + ": the bar stays centred at the bottom",
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, lp.gravity);
            // the bar's own surface, drawn at a real width and the look's own height: the picture is of the bar
            // rather than of a screen, because a screen's frame here comes out empty when no hospital is seeded
            // the surface the mode draws, built here and drawn at a real width: the rail at the top edge, and the
            // card under the tabs when the look docks them. Built here rather than taken from the activity's own bar
            // because the activity's bar is sized by the layout pass, and a bar with no width draws nothing.
            Glass.TabBar drawn = new Glass.TabBar(a, new String[]{"a", "b"}, 0, pick -> { });
            android.graphics.Bitmap img = barShot(a, drawn, "tabbar-look-" + c[0]);
            int top = a.dp(24);
            assertEquals("look " + c[0] + ": the accent rail is drawn at the bar's top edge",
                    UiKit.skin().acc | 0xFF000000, img.getPixel(img.getWidth() / 2, top + a.dp(1)) | 0xFF000000);
            int body = img.getPixel(img.getWidth() / 2, top + a.dp(12));
            boolean panel = c[1] == 1 || UiKit.skin().spec.nav == LayoutSpec.NavBarMode.DOCKED_FLAT;
            assertEquals("look " + c[0] + ": the body is the card when the look docks it and the ground when it does not",
                    (panel ? UiKit.skin().card : UiKit.skin().bg) | 0xFF000000, body | 0xFF000000);
        }
    }


    /** The bar's surface as a picture: its fill, its top line and its accent rail at the look's own height. */
    static android.graphics.Bitmap barShot(MainActivity a, Glass.TabBar bar, String name) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.dp(UiKit.skin().spec.navHeight);
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h + a.dp(24), android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(b);
        // the page behind it, so a transparent bar reads as the page it is drawn on
        c.drawColor(UiKit.skin().bg);
        android.graphics.drawable.Drawable d = bar.getBackground();
        d.setBounds(0, a.dp(24), w, a.dp(24) + h);
        d.draw(c);
        java.io.File dir = ThemeShotsTest.outDir();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(dir, name + ".png"));
        b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        return b;
    }

    static Glass.TabBar findBar(View v) {
        if (v instanceof Glass.TabBar) return (Glass.TabBar) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                Glass.TabBar b = findBar(g.getChildAt(i));
                if (b != null) return b;
            }
        }
        return null;
    }
}
