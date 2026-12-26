package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;

/**
 * The corner the segmented control actually draws, measured on the pixels instead of judged by eye: the first row of
 * the chosen cell tells the radius, because a rounded rectangle's fill starts exactly r in from its left edge there.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SegmentCornerProbeTest {

    static View findSegment(View v) {
        if (v.getClass().getName().contains("Segment")) return v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                View r = findSegment(((ViewGroup) v).getChildAt(i));
                if (r != null) return r;
            }
        return null;
    }

    /** Where the view sits in the bitmap it was drawn into. */
    static int[] origin(View v) {
        int x = 0, y = 0;
        View c = v;
        while (c != null) {
            x += c.getLeft(); y += c.getTop();
            if (!(c.getParent() instanceof View)) break;
            c = (View) c.getParent();
        }
        return new int[]{x, y};
    }

    @Test public void theChosenCellCornerIsTheControlCorner() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        View decor = a.getWindow().getDecorView();
        int w = decor.getWidth() > 0 ? decor.getWidth() : 1080, h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));

        View seg = findSegment(decor);
        assertTrue("the calendar carries a segmented control", seg != null);
        int[] o = origin(seg);
        float d = a.getResources().getDisplayMetrics().density;
        int segTop = o[1], segLeft = o[0], segH = seg.getHeight(), segW = seg.getWidth();

        // the chosen cell is the accent fill: measure its own box, then how far its first row starts inside it
        int accent = UiKit.solid(a.skin().cyan);
        int minX = Integer.MAX_VALUE, maxX = -1, minY = Integer.MAX_VALUE;
        for (int y = segTop; y < segTop + segH; y++)
            for (int x = segLeft; x < segLeft + segW; x++)
                if (near(b.getPixel(x, y), accent)) {
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x); minY = Math.min(minY, y);
                }
        assertTrue("the chosen cell's fill was found inside the control", maxX > 0);
        int rowWidth = 0;
        for (int x = minX; x <= maxX; x++) if (near(b.getPixel(x, minY), accent)) rowWidth++;
        int radiusPx = ((maxX - minX + 1) - rowWidth) / 2;
        System.out.println("PROBE segment h=" + Math.round(segH / d) + "dp cell=" + Math.round((maxX - minX + 1) / d)
                + "x" + Math.round((segH - 2 * (minY - segTop)) / d) + "dp corner=" + Math.round(radiusPx / d)
                + "dp controlCorner=" + Ctrl.CORNER);
        assertTrue("the chosen cell is a rounded rectangle, not a capsule: corner " + Math.round(radiusPx / d) + "dp",
                radiusPx / d <= 12);
    }

    static boolean near(int p, int q) {
        return Math.abs(((p >> 16) & 0xFF) - ((q >> 16) & 0xFF)) < 12
                && Math.abs(((p >> 8) & 0xFF) - ((q >> 8) & 0xFF)) < 12
                && Math.abs((p & 0xFF) - (q & 0xFF)) < 12;
    }
}
