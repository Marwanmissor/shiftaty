package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The day cell's ink, not its boxes: every drawn pixel of every line has to sit inside the circle the day is drawn as.
 *
 * The box a line is measured into is not its ink - the earlier test asserted each line's box was inside the cell, and
 * the glyphs still ran past the circle at 1.3: the descent of «Off» was cut along the foot, and «D» in «D ▲» started
 * outside the circle on the left. So each cell is drawn twice, once with its lines and once without, and the pixels
 * that differ are the ink.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class InkInTheCircleTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private MainActivity open(String lang) {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        // the theme is read once as the app opens, so it is stored before it does
        Selection.prefs(RuntimeEnvironment.getApplication()).edit().clear().putBoolean("themeSel", true)
                .putBoolean("themeFam6", true).putInt("themeFam", 0).putInt("themeMode", 1).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("lang", lang)
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1")
                .putInt("roster", 1)
                // Calm Glass is the theme whose days are circles
                .putBoolean("themeSel", true).putBoolean("themeFam6", true).putInt("themeFam", 0).putInt("themeMode", 1).commit();
        a.hidsC = null;
        ShotTest.seed(a);
        a.tab = 1;
        a.render();
        idle();
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        idle();
        return a;
    }

    private void cells(View v, List<View> out) {
        if (v instanceof ViewGroup && v.getClass().getSimpleName().equals("SquareCell")) { out.add(v); return; }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) cells(g.getChildAt(i), out);
        }
    }

    private static Bitmap draw(View v) {
        Bitmap b = Bitmap.createBitmap(Math.max(1, v.getWidth()), Math.max(1, v.getHeight()), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    private boolean dumped;

    private void check(String lang, float scale) {
        MainActivity a = open(lang);
        List<View> list = new ArrayList<>();
        cells(a.root, list);
        assertTrue(lang + " draws day cells", list.size() >= 20);
        int checked = 0, withTwo = 0;
        for (View c : list) {
            Bitmap with = draw(c);
            int[] vis = new int[c instanceof ViewGroup ? ((ViewGroup) c).getChildCount() : 0];
            for (int i = 0; i < vis.length; i++) {
                View ch = ((ViewGroup) c).getChildAt(i);
                vis[i] = ch.getVisibility();
                ch.setVisibility(View.INVISIBLE);
            }
            Bitmap bare = draw(c);
            for (int i = 0; i < vis.length; i++) ((ViewGroup) c).getChildAt(i).setVisibility(vis[i]);
            // the circle is the cell's own background, drawn on nothing: its bounds are the circle's bounds
            int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = -1, y1 = -1;
            for (int y = 0; y < bare.getHeight(); y++)
                for (int x = 0; x < bare.getWidth(); x++)
                    if ((bare.getPixel(x, y) >>> 24) > 8) {
                        if (x < x0) x0 = x;
                        if (y < y0) y0 = y;
                        if (x > x1) x1 = x;
                        if (y > y1) y1 = y;
                    }
            if (x1 < 0) continue;
            float cx = (x0 + x1) / 2f, cy = (y0 + y1) / 2f;
            float r = Math.min(x1 - x0, y1 - y0) / 2f;
            int ink = 0;
            for (int y = 0; y < with.getHeight(); y++)
                for (int x = 0; x < with.getWidth(); x++) {
                    if (with.getPixel(x, y) == bare.getPixel(x, y)) continue;
                    ink++;
                    double d = Math.hypot(x - cx, y - cy);
                    assertTrue(lang + " at " + scale + ": ink at " + x + "," + y + " is " + Math.round(d)
                            + " from the centre of a circle of radius " + Math.round(r)
                            + " (cell " + c.getWidth() + ", line " + lineOf(c, y) + ")", d <= r + 0.5);
                }
            if (ink == 0 && !dumped) {
                dumped = true;
                try {
                    java.io.FileOutputStream o = new java.io.FileOutputStream("/tmp/shots/inkless.png");
                    with.compress(Bitmap.CompressFormat.PNG, 100, o); o.close();
                    for (int i = 0; i < ((ViewGroup) c).getChildCount(); i++) {
                        View ch = ((ViewGroup) c).getChildAt(i);
                        System.out.println("INKLESS " + lang + " " + scale + " child " + i
                                + " vis=" + ch.getVisibility() + " alpha=" + ch.getAlpha()
                                + " w=" + ch.getWidth() + " h=" + ch.getHeight()
                                + " l=" + ch.getLeft() + " t=" + ch.getTop()
                                + (ch instanceof TextView ? " color=" + Integer.toHexString(((TextView) ch).getCurrentTextColor())
                                   + " size=" + ((TextView) ch).getTextSize() : ""));
                    }
                } catch (Exception e) { System.out.println("INKLESS failed " + e); }
            }
            if (ink > 0) checked++;
            StringBuilder dbg = new StringBuilder();
            if (c instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) c;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View ch = g.getChildAt(i);
                    dbg.append(" [").append(i).append(" h=").append(ch.getHeight())
                       .append(" top=").append(ch.getTop());
                    if (ch instanceof TextView) dbg.append(" size=").append(Math.round(((TextView) ch).getTextSize()))
                       .append(" t=").append(((TextView) ch).getText());
                    dbg.append("]");
                }
            }
            System.out.println("CELL " + lang + " " + scale + " w=" + c.getWidth() + " ink=" + ink + dbg);
            if (c instanceof ViewGroup && ((ViewGroup) c).getChildCount() >= 2) withTwo++;
        }
        assertTrue(lang + " at " + scale + ": cells were drawn and inked (" + checked + ")", checked >= 15);
        assertTrue(lang + " at " + scale + ": a cell carries its second line (" + withTwo + ")", withTwo >= 15);
        System.out.println("INK " + lang + " " + scale + " cells=" + list.size() + " inked=" + checked + " twoLines=" + withTwo);
    }

    private String lineOf(View cell, int y) {
        if (!(cell instanceof ViewGroup)) return "?";
        ViewGroup g = (ViewGroup) cell;
        for (int i = 0; i < g.getChildCount(); i++)
            if (y >= g.getChildAt(i).getTop() && y <= g.getChildAt(i).getBottom())
                return i + " (" + (g.getChildAt(i) instanceof TextView
                        ? String.valueOf(((TextView) g.getChildAt(i)).getText()) : "row") + ")";
        return "outside every line";
    }

    @Test @Config(fontScale = 1.3f) public void theInkStaysInTheCircleAtTheLargestFont() { check("ar", 1.3f); check("en", 1.3f); }

    @Test @Config(fontScale = 1.0f) public void theInkStaysInTheCircleAtTheDefaultFont() { check("ar", 1.0f); check("en", 1.0f); }

    @Test @Config(fontScale = 0.85f) public void theInkStaysInTheCircleAtTheSmallestFont() { check("ar", 0.85f); check("en", 0.85f); }
}
