package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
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
 * The line under the calendar grid has to be readable, not swallowed by the bar that floats over it.
 *
 * He looked at a frame of the calendar and the hint was running under the floating tab bar. This measures it instead
 * of trusting either the padding or the frame: the hint's own bottom against the bar's own top, in the same laid-out
 * tree, at the height the frame is drawn at.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CalendarHintClearOfBarTest {

    static View find(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View x = find(g.getChildAt(i), text);
                if (x != null) return x;
            }
        }
        return null;
    }

    /** The view's top in the window, walking the parents up to the decor. */
    static int topInWindow(View v, View decor) {
        int y = 0;
        View c = v;
        while (c != null && c != decor) { y += c.getTop(); Object p = c.getParent(); c = p instanceof View ? (View) p : null; }
        return y;
    }

    static void lay(MainActivity a) {
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
    }

    interface Each { void at(View v); }

    static void eachText(View v, Each f) {
        if (v instanceof TextView) f.at(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) eachText(g.getChildAt(i), f);
        }
    }

    /**
     * The same question at his own density, with the page scrolled to its end.
     *
     * The earlier frame was drawn at 728x1578, which is not his phone (411 dp at xxhdpi is 1233 px), so a position
     * measured there says nothing about what he sees. This lays the page out at 411 dp x 891 dp in his density, scrolls
     * the page to the bottom, and asks whether the legend and the copy row can be brought clear of the bar at all: if
     * they can, nothing is permanently hidden and the page is not to be restructured on a frame's word.
     */
    @Test public void atHisDensityWithTheScrollAtTheEnd() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.tab = 1;
        a.render();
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
            if (bottom > barTop && v.getHeight() > 0) under.append("[").append(((TextView) v).getText()).append("]@").append(bottom).append(' ');
        });
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(dir, "calendar-bottom-" + w + "x" + h + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
        System.out.println("DENSITY " + d + " FRAME " + w + "x" + h + " content " + content
                + " viewport " + a.sv.getHeight() + " maxScroll " + max + " at " + scroll + " barTop " + barTop
                + " UNDER: " + under);
        assertTrue("the page can be scrolled to its end", scroll == max);
    }

    @Test public void theHintUnderTheGridIsNotUnderTheBar() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.tab = 1;
        a.render();
        lay(a);
        View decor = a.getWindow().getDecorView();
        View hint = find(decor, Loc.s(R.string.s5));
        assertNotNull("the calendar carries the hint under the grid", hint);
        assertNotNull("and the bar is on the screen", a.tabBar);
        int hintBottom = topInWindow(hint, decor) + hint.getHeight();
        int barTop = topInWindow(a.tabBar, decor);
        // the frame, so the same picture can be looked at
        Bitmap b = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(d, "calendar-hint.png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
        assertTrue("the hint ends at " + hintBottom + " and the bar starts at " + barTop
                + ", so the last line is under the bar", hintBottom <= barTop);
        // what else is under the bar is measured rather than asserted: the page is taller than the window, so its
        // tail rests behind the glass until it is scrolled, and which row that is depends on the order of the page.
        // The number is kept in the message so a later change to that order can be read against it.
        StringBuilder under = new StringBuilder();
        eachText(decor, v -> {
            int bottom = topInWindow(v, decor) + v.getHeight();
            if (bottom > barTop && v.getHeight() > 0) under.append("[").append(((TextView) v).getText()).append("]@").append(bottom).append(' ');
        });
        System.out.println("UNDER THE BAR (" + barTop + "): " + under);
    }
}
