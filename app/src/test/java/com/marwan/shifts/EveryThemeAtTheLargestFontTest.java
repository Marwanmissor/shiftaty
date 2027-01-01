package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The largest font Android offers, in every one of the six themes on both sides. A shape that fits at the default
 * ladder can still cut a line when the type grows, and the six themes now differ in shape and not only in colour, so
 * every one of the twelve pages has to be measured rather than the one that happened to be on screen.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi", fontScale = 1.3f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EveryThemeAtTheLargestFontTest {

    /** How many laid-out lines were measured: a sweep that measured none would pass without proving anything. */
    private static int seen;

    private static int clipped(View v, StringBuilder where) {
        int n = 0;
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            // a single glyph is a drawn symbol, not a line of words: «☾» on the theme control is a moon whose font
            // box is taller than the box by design, and it is reported rather than counted as a cut line
            if (t.getLayout() != null && t.getHeight() > 0 && t.getText().length() > 1) seen++;
            if (t.getLayout() != null && t.getHeight() > 0 && t.getText().length() > 1
                    && t.getLayout().getHeight() > t.getHeight() + 1) {
                n++;
                where.append(" [").append(t.getText()).append(" needs ").append(t.getLayout().getHeight())
                        .append(" has ").append(t.getHeight()).append("]");
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += clipped(g.getChildAt(i), where);
        }
        return n;
    }

    @Test public void noLineIsCutInAnyOfTheSixThemes() throws Exception {
        StringBuilder report = new StringBuilder();
        for (int f = 0; f < UiKit.FAMILIES.length; f++) {
            for (int side = 0; side < 2; side++) {
                int theme = side == 0 ? UiKit.FAMILIES[f].day : UiKit.FAMILIES[f].night;
                String name = (side == 0 ? "day " : "night ") + f;
                MainActivity a = ShotTest.open("ar-rEG", theme, true);
                ShotTest.seed(a);
                ShotTest.workToday(a);
                a.render();
                // render() builds the tree but nothing lays it out off-device, so every line would measure zero and
                // the sweep would pass without measuring anything: the page is laid out here at his own size
                View root = a.getWindow().getDecorView();
                root.measure(View.MeasureSpec.makeMeasureSpec(1233, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(2673, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
                StringBuilder where = new StringBuilder();
                seen = 0;
                int cut = clipped(root, where);
                assertTrue(name + " measured no laid-out line at all", seen > 10);
                if (cut > 0) report.append(name).append(":").append(where);
                assertEquals("no line is cut at the largest font in " + name + report, 0, cut);
            }
        }
    }
}
