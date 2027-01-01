package com.marwan.shifts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * The shapes a hospital's progress is drawn in. One place, so every arrangement reads the same two figures.
 *
 * The work order named six: one ring, two bars, two rings side by side, two stacked, two centred, and the compact
 * badge. The seventh is mine - a strip of segments, one per shift in the roster, filled as he attends them - because
 * at 25sp with two hospitals a strip says "three of eleven" without a number, which is the one thing the other six
 * cannot do.
 */
final class HospitalMeter {

    private HospitalMeter() {}

    /** A full-width track with its fill: the shape under a hospital's line. */
    static final class Bar extends View {
        final double frac;
        final int fill, track;
        final float h;
        /** One paint and one rect for the life of the view: an onDraw that allocates is a GC pause per frame. */
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        Bar(Context c, double frac, int fill, int track, float heightDp) {
            super(c);
            this.frac = Math.max(0, Math.min(1, frac));
            this.fill = fill;
            this.track = track;
            this.h = heightDp;
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth();
            float hh = Math.min(getHeight(), dp(h));
            float r = Math.min(Glass.dp(UiKit.skin().m.radius), Math.max(Glass.dp(1), hh * 0.3f));
            p.setColor(track);
            rf.set(0, 0, w, hh);
            cv.drawRoundRect(rf, r, r, p);
            if (frac <= 0.001) return;
            // the fill starts at the side the reader starts from: right to left in Arabic, left to right in English
            float fw = Math.max(hh, w * (float) frac);
            if (UiKit.RTL) rf.set(w - fw, 0, w, hh); else rf.set(0, 0, fw, hh);
            p.setColor(fill);
            cv.drawRoundRect(rf, r, r, p);
        }
        private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    }

    /** The compact badge: the two figures in one small block, beside the row. */
    static View badge(MainActivity a, Attendance at) {
        String t = at.hasRoster() ? DataLayer.countedOf(at) : "—";
        android.widget.TextView v = a.tv(t, UiKit.T_MICRO, a.skin().accInk, true);
        // the look's chip corner and, when the look draws borders, its line: the accent-soft fill is passed as it is,
        // never through solid(), which would raise it to an opaque colour and lose the badge's quiet tone
        v.setBackground(Glass.solidBox(Ctrl.chipRadius(), a.skin().accSoft, a.skin().line,
                Ctrl.bordered() ? Ctrl.borderDp() : 0));
        v.setPadding(a.dp(8), a.dp(3), a.dp(8), a.dp(3));
        v.setGravity(android.view.Gravity.CENTER);
        return v;
    }
}
