package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.os.Looper;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;

/**
 * The pair shapes at the largest font Android offers, on his own screen. PairFitTest measures the centred pair at the
 * default ladder; this asks the same question with 1.3x type, because a shape that fits at 25sp can still cut a line
 * when the type grows.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MeterFitLargestFontTest {

    private static int clipped(View v) {
        int n = 0;
        if (v instanceof TextView) {
            Layout l = ((TextView) v).getLayout();
            if (l != null && l.getHeight() > v.getHeight() + 1) {
                n++;
                System.out.println("LARGECUT needs " + l.getHeight() + " has " + v.getHeight());
            }
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) n += clipped(((ViewGroup) v).getChildAt(i));
        return n;
    }

    private static ViewGroup pairIn(View v) {
        if ("pairMeter".equals(v.getTag())) return (ViewGroup) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                ViewGroup r = pairIn(((ViewGroup) v).getChildAt(i));
                if (r != null) return r;
            }
        return null;
    }

    @Test public void thePairShapesFitAtTheLargestFont() throws Exception {
        for (LayoutSpec.MeterStyle style : new LayoutSpec.MeterStyle[]{
                LayoutSpec.MeterStyle.PAIR_CENTER, LayoutSpec.MeterStyle.PAIR_SIDE}) {
            LayoutSpec.MeterStyle was = UiKit.METER;
            try {
                MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
                ShotTest.seed(a);
                android.content.res.Configuration cfg = new android.content.res.Configuration(
                        a.getResources().getConfiguration());
                cfg.fontScale = 1.3f;
                a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
                UiKit.METER = style;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
                View root = a.getWindow().getDecorView();
                int w = root.getWidth() > 0 ? root.getWidth() : 1080;
                int h = root.getHeight() > 0 ? root.getHeight() : 2200;
                root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, w, h);
                ViewGroup pair = pairIn(root);
                assertTrue(style + ": the pair block is on the page at the largest font", pair != null);
                assertEquals(style + ": one cell per hospital", 2, pair.getChildCount());
                for (int i = 0; i < pair.getChildCount(); i++) {
                    View cell = pair.getChildAt(i);
                    assertTrue(style + ": cell " + i + " runs past the block", cell.getRight() <= pair.getWidth());
                    assertTrue(style + ": cell " + i + " is taller than the block", cell.getBottom() <= pair.getHeight());
                }
                assertEquals(style + ": a line inside the pair block was cut at the largest font", 0, clipped(pair));
                float d = a.getResources().getDisplayMetrics().density;
                System.out.println("LARGEFIT " + style + " block=" + Math.round(pair.getWidth() / d) + "x"
                        + Math.round(pair.getHeight() / d) + "dp");
            } finally {
                UiKit.METER = was;
            }
        }
    }
}
