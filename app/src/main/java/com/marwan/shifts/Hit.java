package com.marwan.shifts;

import android.content.Context;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.TouchDelegate;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.List;

/**
 * Finger-sized touch areas for controls that must keep their picture. A 34dp chip beside a 34dp chip is what he
 * approved on screen; a finger wants 48dp. The picture stays exactly as it is and the row answers the larger area
 * instead: a touch that lands in the padding around a control is handed to that control as if it had been aimed at
 * it. A parent can only hold one TouchDelegate, which is why this one holds several areas and picks the one the
 * touch fell in.
 */
final class Hit extends TouchDelegate {
    private final List<View> views = new ArrayList<>();
    private final List<Rect> rects = new ArrayList<>();

    /** The platform's own constructor asks a view for the touch slop, so it needs a real one to hold on to. */
    Hit(View any) { super(new Rect(), any); }

    void add(View v, Rect r) { views.add(v); rects.add(r); }

    int size() { return rects.size(); }

    Rect rect(int i) { return rects.get(i); }

    View target(int i) { return views.get(i); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        for (int i = 0; i < rects.size(); i++) {
            Rect r = rects.get(i);
            if (!r.contains((int) e.getX(), (int) e.getY())) continue;
            View v = views.get(i);
            MotionEvent c = MotionEvent.obtain(e);
            c.setLocation(e.getX() - v.getLeft(), e.getY() - v.getTop());
            boolean handled = v.dispatchTouchEvent(c);
            c.recycle();
            return handled;
        }
        return false;
    }

    /**
     * Gives every clickable child of a row a finger-sized touch area around the same picture. A child smaller than
     * 48dp keeps its size on screen and gains the room around it; where two children sit closer together than 48dp,
     * their areas meet at the midpoint between them instead of overlapping, so a bigger target never steals a touch
     * from the control beside it. The areas are worked out again after every layout, and a row that has no clickable
     * child yet keeps the areas it already had rather than losing them.
     */
    static void fatFinger(final Context ctx, final ViewGroup row, final int sizeDp) {
        apply(ctx, row, sizeDp);
        row.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> apply(ctx, row, sizeDp));
    }

    private static void apply(Context ctx, ViewGroup row, int sizeDp) {
        if (row == null || row.getWidth() <= 0 || row.getChildCount() == 0) return;
        final int want = Math.round(sizeDp * ctx.getResources().getDisplayMetrics().density);
        int n = row.getChildCount();
        int[] left = new int[n], right = new int[n], top = new int[n], bottom = new int[n];
        for (int i = 0; i < n; i++) left[i] = -1;
        List<View> targets = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            View c = row.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE || !c.isClickable()) continue;
            int cx = (c.getLeft() + c.getRight()) / 2, cy = (c.getTop() + c.getBottom()) / 2;
            left[i] = Math.max(0, cx - want / 2);
            right[i] = cx + want / 2;
            top[i] = Math.max(0, cy - want / 2);
            bottom[i] = Math.min(row.getHeight(), cy + want / 2);
            targets.add(c);
        }
        // two neighbours meet in the middle: whichever is asked for, the finger gets the nearer button
        for (int i = 0; i + 1 < n; i++) {
            if (left[i] < 0 || left[i + 1] < 0) continue;
            View a1 = row.getChildAt(i), a2 = row.getChildAt(i + 1);
            int mid = ((a1.getLeft() + a1.getRight()) / 2 + (a2.getLeft() + a2.getRight()) / 2) / 2;
            right[i] = Math.min(right[i], mid);
            left[i + 1] = Math.max(left[i + 1], mid);
        }
        Hit hit = new Hit(row);
        int k = 0;
        for (int i = 0; i < n; i++) {
            if (left[i] < 0) continue;
            hit.add(targets.get(k++), new Rect(left[i], top[i], right[i], bottom[i]));
        }
        if (hit.size() > 0) row.setTouchDelegate(hit);
    }
}
