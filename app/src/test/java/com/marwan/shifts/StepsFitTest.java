package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Each step keeps its own two lines at any text scale. A fixed row height held the thread together and broke the page
 * at 1.3: the row could not grow, so the second line of every step was given a few pixels, drew outside them and ran
 * over the step below. The rows now take their height from their words, and this measures that on the laid-out page:
 * no line is shorter than its own line box, no row starts before the one above it ends, and the words of one step end
 * before the words of the next begin.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StepsFitTest {

    @Test public void everyLineHasRoomAndTheStepsDoNotCollide() throws Exception {
        for (String lang : new String[]{"ar", "en"}) for (float scale : new float[]{1f, 1.3f}) check(lang, scale);
    }

    void check(String lang, float scale) throws Exception {
        MainActivity a = ShotTest.open(lang, MainActivity.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "").putString("lang", lang)
                .putInt("theme", MainActivity.THEME_LIGHT).commit();
        a.hidsC = null;
        a.tab = 0;
        UiKit.RTL = !"en".equals(lang);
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

        ViewGroup column = (ViewGroup) find(v, "steps");
        assertTrue(lang + " " + scale + ": the steps column was not found", column != null);
        // the flow's own count, not a number written here: the page lists the steps the first run really has
        assertEquals(lang + " " + scale + ": the page lists every step the flow has", SetupScreen.STEPS,
                column.getChildCount());

        int prevBottom = Integer.MIN_VALUE;
        int discLeft = -1;
        for (int i = 0; i < column.getChildCount(); i++) {
            View row = column.getChildAt(i);
            int rowTop = topIn(row, column);
            if (i > 0) {
                View above = column.getChildAt(i - 1);
                assertTrue(lang + " " + scale + ": step " + (i + 1) + " starts at " + rowTop
                                + " but step " + i + " runs to " + (topIn(above, column) + above.getHeight())
                                + ", so the rows overlap",
                        rowTop >= topIn(above, column) + above.getHeight());
            }
            int first = Integer.MAX_VALUE, last = Integer.MIN_VALUE;
            for (TextView t : texts(row)) {
                // the line box the font itself needs, which is what a squashed row takes away
                Paint.FontMetricsInt fm = t.getPaint().getFontMetricsInt();
                int line = fm.descent - fm.ascent;
                assertTrue(lang + " " + scale + ": '" + t.getText() + "' in step " + (i + 1) + " has " + t.getHeight()
                                + "px for a line box of " + line + "px, so it draws outside its row",
                        t.getHeight() >= line - 1);
                int top = rowTop + topIn(t, row);
                first = Math.min(first, top);
                last = Math.max(last, top + t.getHeight());
            }
            if (i > 0) {
                assertTrue(lang + " " + scale + ": the words of step " + i + " end at " + prevBottom
                                + " and the words of step " + (i + 1) + " start at " + first
                                + ", so the two steps collide",
                        first >= prevBottom);
            }
            prevBottom = last;

            View disc = (View) ((ViewGroup) row).getChildAt(0);
            if (discLeft < 0) discLeft = disc.getLeft();
            assertEquals(lang + " " + scale + ": disc " + (i + 1) + " is off the others' left edge",
                    discLeft, disc.getLeft());
            assertTrue(lang + " " + scale + ": step " + (i + 1) + " is shorter than its minimum height",
                    row.getHeight() >= a.dp(52) - 1);
        }
        assertTrue(lang + " " + scale + ": the block is only " + column.getHeight() + "px tall", column.getHeight() > 0);
    }

    /** A view's top measured from an ancestor, which is where two of them can be compared. */
    int topIn(View v, View ancestor) {
        int y = 0;
        for (View p = v; p != ancestor; p = (View) p.getParent()) y += p.getTop();
        return y;
    }

    java.util.List<TextView> texts(View v) {
        java.util.List<TextView> out = new java.util.ArrayList<>();
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(texts(g.getChildAt(i)));
        }
        return out;
    }

    View find(View v, String tag) {
        if (tag.equals(v.getTag())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = find(g.getChildAt(i), tag);
                if (hit != null) return hit;
            }
        }
        return null;
    }
}
