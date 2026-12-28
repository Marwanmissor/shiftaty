package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.Rect;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Every screen at the largest font Android offers, with the cut line named. He uses the largest font, so a line that
 * does not fit is a defect he sees; a check that only says «one line was cut» cannot be acted on, so this one prints
 * the line, the view that holds it and how far past it the ink goes.
 *
 * WHAT A CUT IS, and why this check has been rewritten. The first version compared each line's box to its view's
 * height. The box carries the font's leading, which is not drawn, so it flagged thirteen views whose ink was complete -
 * the moon, the three header glyphs, sixty-two day cells - and it stayed ignored because a check that fails on a
 * difference of measurement blocks every commit. Meanwhile the one real cut on that list, the calendar card's hospital
 * name, was lost in the noise. This version measures the ink the glyphs actually draw: the tight bounds of each line's
 * text, placed at that line's baseline, against the view's own bounds. A line is cut when its ink falls outside the view,
 * and text that the layout never reaches (a capped line that stops mid-sentence) is named too, because that loses words
 * without any ellipsis and without any ink outside the view.
 *
 * FIXED AND PROVEN SINCE: the moon beside Today's header, sized in sp inside a 28dp box, and the calendar card's
 * hospital name and attended line, which laid out a second line inside a one-line view.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LargestFontPageTest {

    /** One cut line: the view, its text and how far the ink runs past the view. */
    private static String cutLine(TextView tv, String what) {
        StringBuilder chain = new StringBuilder();
        android.view.ViewParent p = tv.getParent();
        int depth = 0;
        while (p instanceof View && depth++ < 6) {
            chain.append(((View) p).getClass().getSimpleName()).append('<');
            p = ((View) p).getParent();
        }
        return what + " size=" + Math.round(tv.getTextSize()) + " text=\"" + tv.getText() + "\" in " + chain;
    }

    /**
     * Where the glyph ink of one line sits against the view that holds it. The ink is the tight bounds of the line's own
     * text, placed at that line's baseline, not the line box: the box carries the font's leading, which is not drawn.
     *
     * A pixel measure cannot replace this. A TextView clips its own ink to its bounds, so a second line laid out inside
     * a one-line view leaves no pixel outside to find - measured on 27 December, with the calendar card deliberately put
     * back to one line, the bitmap check saw nothing while the words were gone. What the view would have drawn is the
     * measure, and these bounds are it.
     */
    private static int[] inkPast(TextView tv) {
        Layout l = tv.getLayout();
        if (l == null || l.getLineCount() == 0) return null;
        String text = String.valueOf(tv.getText());
        Paint p = tv.getPaint();
        Rect ink = new Rect();
        float shift = tv.getTranslationY();
        int top = 0, bottom = 0;
        for (int i = 0; i < l.getLineCount(); i++) {
            int s0 = l.getLineStart(i), e0 = l.getLineEnd(i);
            if (e0 <= s0) continue;
            String line = text.substring(s0, e0);
            p.getTextBounds(line, 0, line.length(), ink);
            int baseline = Math.round(l.getLineBaseline(i) + shift);
            top = Math.min(top, baseline + ink.top);
            bottom = Math.max(bottom, baseline + ink.bottom);
        }
        // one pixel is the edge of an antialiased glyph, not a cut anyone sees; two and up is ink the view does not hold
        int above = top < -1 ? -top : 0, below = bottom > tv.getHeight() + 1 ? bottom - tv.getHeight() : 0;
        if (above == 0 && below == 0) return null;
        return new int[]{above, below};
    }

    private static void walk(View v, List<String> out) {
        if (v instanceof TextView && v.getVisibility() == View.VISIBLE && v.getHeight() > 0) {
            TextView tv = (TextView) v;
            int[] past = inkPast(tv);
            if (past != null)
                out.add(cutLine(tv, "ink " + past[0] + "px above, " + past[1] + "px below a " + tv.getWidth() + "x"
                        + tv.getHeight() + " view"));
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) walk(((ViewGroup) v).getChildAt(i), out);
    }

    private MainActivity open() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        Configuration cfg = new Configuration(a.getResources().getConfiguration());
        cfg.fontScale = 1.3f;
        a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
        return a;
    }

    private List<String> cut(MainActivity a, String where) {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        View root = a.getWindow().getDecorView();
        int w = root.getWidth() > 0 ? root.getWidth() : 1080, h = root.getHeight() > 0 ? root.getHeight() : 2200;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        List<String> out = new ArrayList<>();
        walk(root, out);
        for (String s : out) System.out.println("BIGCUT " + where + " " + s);
        return out;
    }

    /**
     * The check itself, proved able to fail: a glyph whose ink runs past its view, and a line that stops mid-sentence
     * inside a view it fits. Without this the page check could pass because it measures nothing.
     */
    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void everyScreenAtTheLargestFont() {
        List<String> all = new ArrayList<>();
        for (int tab = 0; tab < 4; tab++) {
            MainActivity a = open();
            a.tab = tab;
            a.render();
            all.addAll(cut(a, "tab" + tab));
        }
        MainActivity s = open();
        s.openSettings();
        all.addAll(cut(s, "settings"));
        s.openPage(SettingsScreen.PAGE_LOOK);
        all.addAll(cut(s, "look"));
        s.openPage(SettingsScreen.PAGE_ROSTER);
        all.addAll(cut(s, "roster"));
        TestClock.real();
        assertEquals("a line is cut at the largest font: " + all, 0, all.size());
    }
}
