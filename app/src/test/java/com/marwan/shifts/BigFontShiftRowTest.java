package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The shift's own row at the largest font (his voice note, 24 December): the badge «شيفت النهاردة» ran into the
 * shift's title and the hospital's name came out cut.
 *
 * The block is built on its own rather than the whole screen, so the badge and the name compared here are the same
 * row's: Today draws three shift blocks and matching them by text picked one from another block.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi", fontScale = 1.3f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BigFontShiftRowTest {

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static int absTop(View v) {
        int y = 0;
        while (v != null) { y += v.getTop(); v = v.getParent() instanceof View ? (View) v.getParent() : null; }
        return y;
    }

    @Test public void theBadgeTakesItsOwnLineAtTheLargestFont() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.sp.edit().putString("hids", "0").putString("h0", "المستشفى الجوي التخصصي").commit();
        a.hidsC = null;
        TodayScreen t = new TodayScreen(a);
        Calendar td = a.today();
        View block = t.shiftBlock(new int[]{1, 0, 0}, td, td, true);
        block.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        block.layout(0, 0, block.getMeasuredWidth(), block.getMeasuredHeight());

        List<TextView> all = new ArrayList<>();
        collect(block, all);
        TextView title = null, badge = null;
        String badgeToday = Loc.s(R.string.badge_today), badgeNow = Loc.s(R.string.badge_now);
        for (TextView v : all) {
            CharSequence cs = v.getText();
            if (cs == null) continue;
            String str = cs.toString();
            if (title == null && str.contains("المستشفى الجوي التخصصي")) title = v;
            if (badge == null && (str.equals(badgeToday) || str.equals(badgeNow))) badge = v;
        }
        assertTrue("the shift's row is on the block", title != null);
        assertTrue("and its badge is", badge != null);
        int badgeBottom = absTop(badge) + badge.getHeight(), titleTop = absTop(title);
        assertTrue("the badge is on a line of its own: badge ends at " + badgeBottom
                        + ", the name starts at " + titleTop,
                badgeBottom <= titleTop);
    }
}
