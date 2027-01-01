package com.marwan.shifts;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/**
 * Chips that wrap onto as many lines as they need (reviewer M14).
 *
 * The weekly chart's record buttons sat in one row that neither wrapped nor scrolled, so five of them ran off the
 * card and the last ones could not be tapped at all. This lays them out in lines, in the reading direction: the first
 * chip of a line starts at the edge the language starts from, and a chip that does not fit moves to the next line
 * instead of off the screen.
 */
final class FlowRow extends ViewGroup {

    private final int gap;

    FlowRow(Context c, int gapPx) {
        super(c);
        this.gap = gapPx;
    }

    private int lineWidth(int width, int[] xs, int[] ys, int[] hs, int[] ws) {
        int x = 0, y = 0, lineH = 0, widest = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View ch = getChildAt(i);
            int cw = ws[i], chh = hs[i];
            if (x > 0 && x + cw > width) { x = 0; y += lineH + gap; lineH = 0; }
            xs[i] = x;
            ys[i] = y;
            x += cw + gap;
            lineH = Math.max(lineH, chh);
            widest = Math.max(widest, x - gap);
        }
        return widest;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        // its own padding counts: the chips used to be laid from the very edge and the padding then cut their tops off
        int sides = getPaddingLeft() + getPaddingRight(), ends = getPaddingTop() + getPaddingBottom();
        int width = Math.max(0, MeasureSpec.getSize(wSpec) - sides);
        int n = getChildCount();
        int[] xs = new int[n], ys = new int[n], hs = new int[n], ws = new int[n];
        for (int i = 0; i < n; i++) {
            View ch = getChildAt(i);
            // the width is the row's own, and the height is the chip's business: passing the row's height spec down
            // made a chip in a row given a fixed height measure to that height and lose its own (the sealed plan item
            // on FlowRow)
            measureChild(ch, MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            ws[i] = ch.getMeasuredWidth();
            hs[i] = ch.getMeasuredHeight();
        }
        int widest = lineWidth(width, xs, ys, hs, ws);
        int height = 0;
        for (int i = 0; i < n; i++) height = Math.max(height, ys[i] + hs[i]);
        setMeasuredDimension(resolveSize(widest + sides, wSpec), resolveSize(height + ends, hSpec));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = getPaddingLeft(), top = getPaddingTop();
        int width = r - l - left - getPaddingRight();
        int n = getChildCount();
        int[] xs = new int[n], ys = new int[n], hs = new int[n], ws = new int[n];
        for (int i = 0; i < n; i++) {
            ws[i] = getChildAt(i).getMeasuredWidth();
            hs[i] = getChildAt(i).getMeasuredHeight();
        }
        lineWidth(width, xs, ys, hs, ws);
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        for (int i = 0; i < n; i++) {
            int x = left + (rtl ? width - xs[i] - ws[i] : xs[i]), y = top + ys[i];
            getChildAt(i).layout(x, y, x + ws[i], y + hs[i]);
        }
    }
}
