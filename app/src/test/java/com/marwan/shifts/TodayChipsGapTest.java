package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The six answers on Today keep their gaps (his phone, build 79).
 *
 * With the border off, the two rows of white chips sat one on top of the other and read as one block. This measures
 * the grid he sent a picture of: the two rows of three, and the space between them after they are laid out.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodayChipsGapTest {

    private static boolean rowOf3(View v) {
        if (!(v instanceof LinearLayout)) return false;
        LinearLayout l = (LinearLayout) v;
        if (l.getChildCount() != 3) return false;
        for (int i = 0; i < 3; i++) if (!(l.getChildAt(i) instanceof TextView)) return false;
        return true;
    }

    @Test public void theTwoRowsAreSeparated() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        TodayScreen t = new TodayScreen(a);
        // the six answers, built for a shift of the kind that is running this morning
        View chips = t.focusChips(new int[]{1, 0, 0}, a.today());
        chips.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        chips.layout(0, 0, chips.getMeasuredWidth(), chips.getMeasuredHeight());
        // two rows of three, and not necessarily only two children: once the shift has begun with nothing said about
        // it, a line above the rows says so. The rows are found by their shape, not by their position, so the test
        // does not flip at the hour a shift starts - it was passing before 20:00 and failing after it.
        assertTrue("the grid is a column", chips instanceof LinearLayout);
        LinearLayout g = (LinearLayout) chips;
        View r1 = null, r2 = null;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (!rowOf3(c)) continue;
            if (r1 == null) r1 = c; else if (r2 == null) r2 = c;
        }
        assertTrue("the grid is two rows of three", r1 != null && r2 != null);
        assertTrue("each row is three answers", rowOf3(r1) && rowOf3(r2));
        int gapPx = r2.getTop() - r1.getBottom();
        assertTrue("the two rows are apart: " + gapPx + "px between them", gapPx >= 12);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) ((LinearLayout) r1).getChildAt(0).getLayoutParams();
        assertTrue("and the chips keep their own gap: " + lp.getMarginEnd() + "px", lp.getMarginEnd() >= 12);
    }
}
