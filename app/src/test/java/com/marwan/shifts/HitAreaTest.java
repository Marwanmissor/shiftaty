package com.marwan.shifts;

import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The finger's room around a small control. The picture keeps its size; the row answers a 48dp area around it, and
 * two neighbours meet in the middle rather than overlapping.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class HitAreaTest {

    static int[] taps = new int[2];
    static boolean[] touched = new boolean[2];
    static java.util.List<String> seen = new java.util.ArrayList<>();

    static int dp(MainActivity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    static LinearLayout row(MainActivity a, int sizeDp, int gapDp) {
        int size = dp(a, sizeDp), gap = dp(a, gapDp);
        LinearLayout r = new LinearLayout(a);
        r.setGravity(android.view.Gravity.CENTER_VERTICAL);
        taps = new int[2];
        touched = new boolean[2];
        seen = new java.util.ArrayList<>();
        for (int i = 0; i < 2; i++) {
            final int which = i;
            View v = new View(a) {
                @Override public boolean onTouchEvent(MotionEvent e) {
                    int act = e.getActionMasked();
                    if (act == MotionEvent.ACTION_DOWN) touched[which] = true;
                    seen.add(which + ":" + act);
                    if (act == MotionEvent.ACTION_UP) taps[which]++;
                    return true;
                }
            };
            v.setOnClickListener(x -> taps[which]++);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(size, size);
            p.setMargins(i == 0 ? 0 : gap, 0, 0, 0);
            r.addView(v, p);
        }
        r.measure(View.MeasureSpec.makeMeasureSpec(dp(a, 400), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dp(a, 80), View.MeasureSpec.EXACTLY));
        r.layout(0, 0, dp(a, 400), dp(a, 80));
        return r;
    }

    static Hit areas(MainActivity a, LinearLayout r) {
        Hit.fatFinger(a, r, 48);
        assertTrue("the row answers a larger area", r.getTouchDelegate() instanceof Hit);
        return (Hit) r.getTouchDelegate();
    }

    /** A 34dp chip answers a touch just outside its picture, on the side away from its neighbour. */
    @Test public void aTouchBesideThePictureStillReachesTheButton() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = row(a, 34, 40);
        Hit h = areas(a, r);
        View first = r.getChildAt(0);
        int cy = (first.getTop() + first.getBottom()) / 2;
        int i = -1;
        for (int q = 0; q < h.size(); q++) if (h.target(q) == first) i = q;
        assertTrue("the first chip has an area", i >= 0);
        android.graphics.Rect rc = h.rect(i);
        assertTrue("the area is taller than the picture", rc.height() > first.getHeight());
        float x = first.getRight() + 4, y = cy;
        assertTrue("the touch is outside the picture", x > first.getRight());
        assertTrue("but inside the finger's area", rc.contains((int) x, (int) y));
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0));
        assertTrue("the touch outside the picture reached the first chip", touched[0]);
        assertFalse("and not its neighbour", touched[1]);
    }

    /** And the platform consults it: a touch in the padding, dispatched to the row, reaches the chip. */
    @Test public void theRowItselfSendsThePaddingTouchToTheChip() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = row(a, 34, 40);
        areas(a, r);
        View first = r.getChildAt(0);
        int cy = (first.getTop() + first.getBottom()) / 2;
        float x = first.getRight() + 4;
        r.dispatchTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, cy, 0));
        assertTrue("the row handed the touch to the chip beside it", touched[0]);
        assertFalse("and not to the other one", touched[1]);
    }

    /**
     * A delegate that is replaced lets go of the gesture it was holding: after a new layout pass the old one still
     * believed a finger was down, and its reused event was never given back.
     */
    @Test public void aReplacedDelegateEndsTheGestureItHeld() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = row(a, 34, 40);
        Hit first = areas(a, r);
        View chip = r.getChildAt(0);
        float x = chip.getRight() + 4, y = (chip.getTop() + chip.getBottom()) / 2;
        first.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0));
        assertNotNull("the old delegate holds a gesture", first.active());
        Hit second = areas(a, r);
        assertNotSame("a new delegate took the row", first, second);
        assertNull("and the old one let go", first.active());
    }

    /** The whole gesture: down inside and up inside is a click. */
    @Test public void downAndUpInsideIsAClick() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = row(a, 34, 40);
        Hit h = areas(a, r);
        View first = r.getChildAt(0);
        float x = first.getRight() + 4, y = (first.getTop() + first.getBottom()) / 2;
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0));
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, x, y, 0));
        assertEquals("one click", 1, taps[0]);
        assertNull("and the gesture is over", h.active());
    }

    /** A press that drifts off the area keeps the control it started on, so the lift still reaches it. */
    @Test public void aMoveOffTheAreaKeepsTheSameControl() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = row(a, 34, 40);
        Hit h = areas(a, r);
        View first = r.getChildAt(0);
        float x = first.getRight() + 4, y = (first.getTop() + first.getBottom()) / 2;
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0));
        assertSame("the first chip holds the gesture", first, h.active());
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_MOVE, x + 400, y + 400, 0));
        assertSame("and still holds it after the move", first, h.active());
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, x + 400, y + 400, 0));
        assertTrue("the first chip saw the whole gesture", seen.contains("0:" + MotionEvent.ACTION_DOWN)
                && seen.contains("0:" + MotionEvent.ACTION_MOVE) && seen.contains("0:" + MotionEvent.ACTION_UP));
        assertFalse("the other chip saw none of it", seen.contains("1:" + MotionEvent.ACTION_UP));
        assertNull("and the gesture is over", h.active());
    }

    /** A cancel ends the gesture and the control hears it. */
    @Test public void aCancelEndsTheGesture() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = row(a, 34, 40);
        Hit h = areas(a, r);
        View first = r.getChildAt(0);
        float x = first.getRight() + 4, y = (first.getTop() + first.getBottom()) / 2;
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0));
        h.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, x, y, 0));
        assertTrue("the control was told the gesture was cancelled", seen.contains("0:" + MotionEvent.ACTION_CANCEL));
        assertNull("and nothing is held afterwards", h.active());
        assertEquals("a cancel is not a click", 0, taps[0]);
    }

    /** Two chips 5dp apart do not steal each other's touches: their areas meet in the middle. */
    @Test public void twoNeighboursMeetInTheMiddle() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = row(a, 34, 5);
        Hit h = areas(a, r);
        assertEquals("both chips have an area", 2, h.size());
        android.graphics.Rect one = h.rect(0), two = h.rect(1);
        assertTrue("the first area ends where the second begins", one.right <= two.left);
        // and no point of the row is claimed by both: the boundary belongs to exactly one of them
        int shared = 0;
        for (int x = 0; x < r.getWidth(); x++) if (one.contains(x, one.centerY()) && two.contains(x, two.centerY())) shared++;
        assertEquals("no point is claimed by both chips", 0, shared);
    }
}
