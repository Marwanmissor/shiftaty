package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import static org.junit.Assert.assertTrue;

/**
 * The numeral inside a step disc sits in the middle of the circle, not above it. A TextView centres its line box, and
 * that box keeps room under the baseline for descenders a digit never uses, so the ink rode high. This reads the
 * drawn position of the ink, not the setting that produced it, and checks it at the default text scale and at the
 * largest one the app is likely to meet.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StepsNumeralTest {

    @Test public void theNumeralIsCentredInItsDisc() throws Exception {
        check(1f);
        check(1.3f);
    }

    void check(float scale) throws Exception {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "").putString("lang", "ar")
                .putInt("theme", MainActivity.THEME_LIGHT).putString("start_style", "steps").commit();
        a.hidsC = null;
        a.tab = 0;
        UiKit.RTL = true;
        if (scale != 1f) {
            android.content.res.Configuration c = new android.content.res.Configuration(a.getResources().getConfiguration());
            c.fontScale = scale;
            a.getResources().updateConfiguration(c, a.getResources().getDisplayMetrics());
        }
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080, h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);

        int seen = 0;
        for (TextView num : numerals(v)) {
            View disc = (View) num.getParent();          // the numeral fills its disc
            Paint p = num.getPaint();
            Paint.FontMetricsInt fm = p.getFontMetricsInt();
            Rect r = new Rect();
            String t = num.getText().toString();
            p.getTextBounds(t, 0, t.length(), r);
            // where the ink actually lands: the baseline the view reports, then the glyph's own box
            float baseline = num.getTop() + num.getTranslationY() + num.getBaseline();
            float inkTop = baseline + r.top, inkBottom = baseline + r.bottom;
            float inkCentre = (inkTop + inkBottom) / 2f;
            // the disc's own middle, in the disc's own coordinates: the numeral is its child, so its top is already
            // measured from the disc. Reading the disc's top in the row instead compared two different spaces and
            // only agreed while the disc sat at the row's corner.
            float discCentre = disc.getHeight() / 2f;
            float off = Math.abs(inkCentre - discCentre);
            assertTrue("scale " + scale + ": numeral " + t + " sits " + off + "px off the disc's middle",
                    off <= 1.5f);
            // and it is centred across too: the numeral fills the disc and its gravity centres the glyph run in it
            float inkX = (num.getLeft() + num.getRight()) / 2f + num.getTranslationX();
            float discX = disc.getWidth() / 2f;
            assertTrue("scale " + scale + ": numeral " + t + " is " + Math.abs(inkX - discX) + "px off sideways",
                    Math.abs(inkX - discX) <= 2f);
            seen++;
        }
        assertTrue("no disc numerals were found in the page", seen >= 3);
    }

    java.util.List<TextView> numerals(View v) {
        java.util.List<TextView> out = new java.util.ArrayList<>();
        if (v instanceof TextView) {
            String t = ((TextView) v).getText().toString();
            if (t.length() == 1 && v.getParent() instanceof FrameLayout) out.add((TextView) v);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(numerals(g.getChildAt(i)));
        }
        return out;
    }
}
