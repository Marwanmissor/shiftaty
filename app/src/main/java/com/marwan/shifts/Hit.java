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
 *
 * A gesture belongs to the control that took its ACTION_DOWN. Every later event of that gesture - a move that drifts
 * off the area, the lift, a cancel - goes to the same control, which is how a view's own press works: without that,
 * a press that started on a chip and lifted a few dp away delivered the lift to a different chip and neither one
 * fired its click.
 */
final class Hit extends TouchDelegate {
    private final List<View> views = new ArrayList<>();
    private final List<Rect> rects = new ArrayList<>();
    /** The control that took this gesture's ACTION_DOWN, or null when the gesture did not start in an area. */
    private View active;
    /** One event reused for the whole gesture: a move does not need a new object every time it arrives. */
    private MotionEvent reuse;

    /** The platform's own constructor asks a view for the touch slop, so it needs a real one to hold on to. */
    Hit(View any) { super(new Rect(), any); }

    void add(View v, Rect r) { views.add(v); rects.add(r); }

    int size() { return rects.size(); }

    Rect rect(int i) { return rects.get(i); }

    View target(int i) { return views.get(i); }

    /** The control holding the current gesture, or null between gestures. */
    View active() { return active; }

    @Override public boolean onTouchEvent(MotionEvent e) {
        final int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            end();
            for (int i = 0; i < rects.size(); i++) {
                if (!rects.get(i).contains((int) e.getX(), (int) e.getY())) continue;
                active = views.get(i);
                reuse = MotionEvent.obtain(e);
                return send(active, e);
            }
            return false;
        }
        if (active == null) return false;
        boolean handled = send(active, e);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) end();
        return handled;
    }

    /** Hands one event to the control that owns the gesture, in that control's own coordinates. */
    private boolean send(View v, MotionEvent e) {
        MotionEvent c = reuse != null ? reuse : MotionEvent.obtain(e);
        c.setAction(e.getAction());
        c.setLocation(e.getX() - v.getLeft(), e.getY() - v.getTop());
        boolean handled = v.dispatchTouchEvent(c);
        if (reuse == null) c.recycle();
        return handled;
    }

    /** The gesture is over: nothing is held, and the reused event goes back. */
    private void end() {
        active = null;
        if (reuse != null) { reuse.recycle(); reuse = null; }
    }

    /**
     * Gives every clickable child of a row a finger-sized touch area around the same picture. A child smaller than
     * 48dp keeps its size on screen and gains the room around it; where two clickable children sit closer together
     * than 48dp, their areas meet at the midpoint between them instead of overlapping, so a bigger target never
     * steals a touch from the control beside it. A child that is not clickable is not a neighbour and does not
     * break the pair: the clickable controls on either side of it still meet in the middle. The areas are worked out
     * again after every layout, and a row that has no clickable child yet keeps the areas it already had.
     */
    static void fatFinger(final Context ctx, final ViewGroup row, final int sizeDp) {
        apply(ctx, row, sizeDp);
        row.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> apply(ctx, row, sizeDp));
    }

    /**
     * Two neighbours meet in the middle, so whichever is asked for the finger gets the nearer control. Which of the
     * two is the left one is a question about the layout, not about the order: in Arabic the row is right to left and
     * child 0 is the RIGHT control. Assuming the order cut both rectangles the wrong way round, so in every Arabic
     * row the expansion put each area on its neighbour's side and a tap just beside a control reached neither.
     */
    static void split(List<View> targets, List<Rect> areas) {
        for (int i = 0; i + 1 < targets.size(); i++) {
            View a1 = targets.get(i), a2 = targets.get(i + 1);
            int c1 = (a1.getLeft() + a1.getRight()) / 2, c2 = (a2.getLeft() + a2.getRight()) / 2;
            int mid = (c1 + c2) / 2;
            int left = c1 <= c2 ? i : i + 1, right = c1 <= c2 ? i + 1 : i;
            areas.get(left).right = Math.min(areas.get(left).right, mid);
            areas.get(right).left = Math.max(areas.get(right).left, mid);
        }
    }

    /** A finger's own size, and the floor the safe-corners guard holds whatever the look asks for. */
    static final int FINGER_DP = 48;

    private static void apply(Context ctx, ViewGroup row, int sizeDp) {
        if (row == null || row.getWidth() <= 0 || row.getChildCount() == 0) return;
        // the safe-corners guard (work order 90, section 4, fourth guard): a compressed look asks for a smaller
        // target, and the finger does not get smaller because the layout did. Nothing below 48dp is ever laid out,
        // whichever look is on screen - the picture keeps its size, the room around it does not shrink.
        final int want = Math.round(Math.max(FINGER_DP, sizeDp) * ctx.getResources().getDisplayMetrics().density);
        List<View> targets = new ArrayList<>();
        List<Rect> areas = new ArrayList<>();
        for (int i = 0; i < row.getChildCount(); i++) {
            View c = row.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE || !c.isClickable()) continue;
            int cx = (c.getLeft() + c.getRight()) / 2, cy = (c.getTop() + c.getBottom()) / 2;
            areas.add(new Rect(Math.max(0, cx - want / 2), Math.max(0, cy - want / 2),
                    Math.min(row.getWidth(), cx + want / 2), Math.min(row.getHeight(), cy + want / 2)));
            targets.add(c);
        }
        if (targets.isEmpty()) return;
        // two neighbours meet in the middle: whichever is asked for, the finger gets the nearer control
        split(targets, areas);
        Hit hit = new Hit(row);
        for (int i = 0; i < targets.size(); i++) hit.add(targets.get(i), areas.get(i));
        // the delegate this replaces lets go of whatever gesture it was holding: a layout pass during a
        // press used to leave the old one believing a finger was still down, with its reused event
        // never given back (the sealed plan item on Hit.apply)
        if (row.getTouchDelegate() instanceof Hit) ((Hit) row.getTouchDelegate()).end();
        row.setTouchDelegate(hit);
    }
}
