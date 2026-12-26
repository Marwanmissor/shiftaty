package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.graphics.Rect;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * TalkBack's focus box sits on the cell that is actually drawn there.
 *
 * One rectangle served the bottom bar and every segment: it was hard-coded right-to-left, which is right for the bar
 * in both languages and wrong for a segment, which mirrors with the language - so in English the box for the first
 * cell sat on the second one (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SegmentA11yBoundsTest {

    static Rect boundsOf(View v, int i) {
        AccessibilityNodeProvider p = v.getAccessibilityNodeProvider();
        AccessibilityNodeInfo n = p.createAccessibilityNodeInfo(i);
        Rect r = new Rect();
        n.getBoundsInParent(r);
        return r;
    }

    static Glass.Segment segment(MainActivity a, int w) {
        Glass.Segment s = new Glass.Segment(a, new String[]{"A", "B"}, new int[]{UiKit.skin().cyan, UiKit.skin().mag}, 0, i -> { });
        s.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(60, View.MeasureSpec.EXACTLY));
        s.layout(0, 0, w, 60);
        return s;
    }

    @Test public void inEnglishTheFirstCellIsOnTheLeft() {
        UiKit.RTL = false;
        MainActivity a = ShotTest.open("en", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        Glass.Segment s = segment(a, 400);
        Rect r0 = boundsOf(s, 0), r1 = boundsOf(s, 1);
        System.out.println("A11Y en r0=" + r0 + " r1=" + r1);
        assertTrue("the first cell's box is on the left half", r0.left < 200 && r0.right <= 200);
        assertTrue("the second cell's box is on the right half", r1.left >= 200);
    }

    @Test public void inArabicTheFirstCellIsOnTheRight() {
        UiKit.RTL = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        Glass.Segment s = segment(a, 400);
        Rect r0 = boundsOf(s, 0), r1 = boundsOf(s, 1);
        System.out.println("A11Y ar r0=" + r0 + " r1=" + r1);
        assertTrue("the first cell's box is on the right half", r0.left >= 200);
        assertTrue("the second cell's box is on the left half", r1.right <= 200);
    }

    @Test public void theBottomBarIsRightToLeftInEnglishToo() {
        UiKit.RTL = false;
        MainActivity a = ShotTest.open("en", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        Glass.TabBar b = new Glass.TabBar(a, new String[]{"Today", "Stats"}, 0, i -> { });
        b.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(68, View.MeasureSpec.EXACTLY));
        b.layout(0, 0, 400, 68);
        Rect r0 = boundsOf(b, 0);
        System.out.println("A11Y bar en r0=" + r0);
        assertTrue("the bar's first tab stays on the right in English", r0.left >= 200);
    }
}
