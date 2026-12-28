package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The bottom of Statistics at his density: can the weekly chart's axis labels be brought clear of the floating bar?
 *
 * The frame at the new ladder showed the labels behind the bar in the first viewport. That is either the page
 * continuing below the fold or a real overlap, and this measures it the way the calendar was measured: lay the page
 * out at 411 dp x 891 dp, scroll it to its end, and print what is still under the bar.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StatsBottomClearTest {

    static int topInWindow(View v, View decor) {
        int y = 0;
        View c = v;
        while (c != null && c != decor) { y += c.getTop(); Object p = c.getParent(); c = p instanceof View ? (View) p : null; }
        return y;
    }

    interface Each { void at(View v); }

    static void eachText(View v, Each f) {
        if (v instanceof TextView) f.at(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) eachText(g.getChildAt(i), f);
        }
    }

    @Test public void theChartsLabelsCanBeBroughtClearOfTheBar() throws Exception {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        a.tab = MainActivity.TAB_STATS;
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofSeconds(2));
        float d = a.getResources().getDisplayMetrics().density;
        int w = Math.round(411 * d), h = Math.round(891 * d);
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        int content = a.sv.getChildCount() > 0 ? a.sv.getChildAt(0).getHeight() : 0;
        int max = Math.max(0, content - a.sv.getHeight());
        a.sv.scrollTo(0, max);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        int scroll = a.sv.getScrollY();
        int barTop = topInWindow(a.tabBar, decor);
        StringBuilder under = new StringBuilder();
        eachText(decor, v -> {
            int bottom = topInWindow(v, decor) + v.getHeight() - scroll;
            if (bottom > barTop && v.getHeight() > 0 && ((TextView) v).getText().length() > 0)
                under.append("[").append(((TextView) v).getText()).append("]@").append(bottom).append(' ');
        });
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(dir, "stats-bottom-" + w + "x" + h + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
        System.out.println("STATS density " + d + " frame " + w + "x" + h + " content " + content
                + " viewport " + a.sv.getHeight() + " maxScroll " + max + " at " + scroll
                + " barTop " + barTop + " UNDER: " + under);
        assertTrue("the page scrolls to its end", scroll == max);
    }
}
