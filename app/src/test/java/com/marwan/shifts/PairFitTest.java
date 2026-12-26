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
 * The two pair shapes that are not the side pair, measured at the default preset's own ladder (25/17/14/12/10) rather
 * than at the smaller one the app shipped with. Type that grows on the default look is exactly what can push the block
 * into the rows underneath it, so this measures the laid-out page: each shape's own cells stay inside it, the rows
 * below start after it ends, and no line in it was given less height than its font needs.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PairFitTest {

    /** The default preset's ladder, as LayoutSpec.PANEL carries it. */
    static void defaultLadder() {
        UiKit.T_DISPLAY = 25; UiKit.T_TITLE = 17; UiKit.T_BODY = 14;
        UiKit.T_SMALL = 12; UiKit.T_MICRO = 10; UiKit.T_NUM = 17;
    }

    static ViewGroup pairIn(View v) {
        if ("pairMeter".equals(v.getTag())) return (ViewGroup) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                ViewGroup r = pairIn(((ViewGroup) v).getChildAt(i));
                if (r != null) return r;
            }
        return null;
    }

    static int clipped(View v) {
        int n = 0;
        if (v instanceof TextView) {
            Layout l = ((TextView) v).getLayout();
            if (l != null && l.getHeight() > v.getHeight() + 1) n++;
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) n += clipped(((ViewGroup) v).getChildAt(i));
        return n;
    }

    @Test public void bothNewPairShapesFitTheDefaultLadder() throws Exception {
        for (LayoutSpec.MeterStyle style : new LayoutSpec.MeterStyle[]{
                LayoutSpec.MeterStyle.PAIR_STACK, LayoutSpec.MeterStyle.PAIR_CENTER}) {
            check(style);
        }
    }

    void check(LayoutSpec.MeterStyle style) throws Exception {
        LayoutSpec.MeterStyle was = UiKit.METER;
        try {
            MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
            ShotTest.seed(a);
            defaultLadder();
            UiKit.METER = style;
            a.render();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
            View root = a.getWindow().getDecorView();
            int w = root.getWidth() > 0 ? root.getWidth() : 1080, h = root.getHeight() > 0 ? root.getHeight() : 2200;
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);

            ViewGroup pair = pairIn(root);
            assertTrue(style + ": the pair block was not found on the page", pair != null);
            assertEquals(style + ": the pair block holds one cell per hospital with a roster", 2, pair.getChildCount());
            for (int i = 0; i < pair.getChildCount(); i++) {
                View cell = pair.getChildAt(i);
                assertTrue(style + ": cell " + i + " starts at " + cell.getLeft() + " left of its block",
                        cell.getLeft() >= 0);
                assertTrue(style + ": cell " + i + " runs to " + cell.getRight() + " past a block " + pair.getWidth()
                        + " wide", cell.getRight() <= pair.getWidth());
                assertTrue(style + ": cell " + i + " runs to " + cell.getBottom() + " past a block "
                        + pair.getHeight() + " tall", cell.getBottom() <= pair.getHeight());
            }
            assertEquals(style + ": a line in the pair block was cut", 0, clipped(pair));

            ViewGroup holder = (ViewGroup) pair.getParent();
            int idx = holder.indexOfChild(pair);
            int pairBottom = pair.getTop() + pair.getHeight();
            for (int i = idx + 1; i < holder.getChildCount(); i++) {
                View after = holder.getChildAt(i);
                if (after.getVisibility() != View.VISIBLE) continue;
                assertTrue(style + ": the rows start at " + after.getTop() + " but the pair block runs to "
                        + pairBottom, after.getTop() >= pairBottom);
                break;
            }
            // a quarter of the page is my call: the block is a shape above the rows, not the page's main event, and
            // the default ladder's rings take about an eighth of it
            assertTrue(style + ": the pair block takes " + (100 * pair.getHeight() / h) + "% of the page",
                    pair.getHeight() <= h / 4);
            assertEquals(style + ": something on the page was cut", 0, clipped(root));
            float d = a.getResources().getDisplayMetrics().density;
            System.out.println("PAIRFIT " + style + " block=" + Math.round(pair.getWidth() / d) + "x"
                    + Math.round(pair.getHeight() / d) + "dp cells=" + pair.getChildCount()
                    + " rowsStart=" + Math.round((pairBottom) / d) + "dp page=" + Math.round(w / d) + "x"
                    + Math.round(h / d) + "dp clipped=" + clipped(root));
        } finally {
            UiKit.METER = was;
        }
    }
}
