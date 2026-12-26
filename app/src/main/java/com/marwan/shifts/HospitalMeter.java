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
        Bar(Context c, double frac, int fill, int track, float heightDp) {
            super(c);
            this.frac = Math.max(0, Math.min(1, frac));
            this.fill = fill;
            this.track = track;
            this.h = heightDp;
        }
        @Override protected void onDraw(Canvas cv) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float hh = Math.min(getHeight(), dp(h));
            float r = hh / 2f;
            p.setColor(track);
            cv.drawRoundRect(new RectF(0, 0, getWidth(), hh), r, r, p);
            p.setColor(fill);
            cv.drawRoundRect(new RectF(0, 0, Math.max(hh, getWidth() * (float) frac), hh), r, r, p);
        }
        private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    }

    /**
     * One block per shift in the roster, filled for the ones he attended: a strip that is read at a glance and needs
     * no number beside it. Eleven shifts is eleven blocks; a roster too large for the width falls back to a bar.
     */
    static final class Strip extends View {
        final int done, total;
        final int fill, rest;
        final float h;
        Strip(Context c, int done, int total, int fill, int rest, float heightDp) {
            super(c);
            this.done = Math.max(0, done);
            this.total = Math.max(0, total);
            this.fill = fill;
            this.rest = rest;
            this.h = heightDp;
        }
        @Override protected void onDraw(Canvas cv) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float hh = Math.min(getHeight(), dp(h));
            float gap = dp(3);
            int n = total > 0 && total <= 24 ? total : 0;
            if (n == 0) {   // too many to draw as blocks: one track, filled by the fraction
                float r = hh / 2f;
                p.setColor(rest);
                cv.drawRoundRect(new RectF(0, 0, getWidth(), hh), r, r, p);
                p.setColor(fill);
                float f = total > 0 ? Math.min(1f, done / (float) total) : 0f;
                cv.drawRoundRect(new RectF(0, 0, Math.max(hh, getWidth() * f), hh), r, r, p);
                return;
            }
            float w = (getWidth() - gap * (n - 1)) / n;
            float r = Math.min(hh / 2f, w / 2f);
            for (int i = 0; i < n; i++) {
                float x = i * (w + gap);
                p.setColor(i < done ? fill : rest);
                cv.drawRoundRect(new RectF(x, 0, x + w, hh), r, r, p);
            }
        }
        private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    }

    /** The compact badge: the two figures in one small block, beside the row. */
    static View badge(MainActivity a, Attendance at) {
        String t = at.hasRoster() ? DataLayer.attendedOf(at) : "—";
        android.widget.TextView v = a.tv(t, UiKit.T_MICRO, a.skin().acc, true);
        v.setBackground(Glass.solidBox(9, UiKit.solid(a.skin().accSoft), 0, 0));
        v.setPadding(a.dp(8), a.dp(3), a.dp(8), a.dp(3));
        v.setGravity(android.view.Gravity.CENTER);
        return v;
    }
}
