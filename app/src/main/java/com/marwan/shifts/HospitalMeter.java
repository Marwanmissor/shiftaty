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

    /**
     * One block per shift in the roster, filled for the ones he attended: a strip that is read at a glance and needs
     * no number beside it. Eleven shifts is eleven blocks; a roster too large for the width falls back to a bar.
     */
    static final class Strip extends View {
        final int done, total;
        final int fill, rest;
        final float h;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        Strip(Context c, int done, int total, int fill, int rest, float heightDp) {
            super(c);
            this.done = Math.max(0, done);
            this.total = Math.max(0, total);
            this.fill = fill;
            this.rest = rest;
            this.h = heightDp;
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth();
            float hh = Math.min(getHeight(), dp(h));
            float gap = dp(3);
            int n = total > 0 && total <= 24 ? total : 0;
            if (n == 0) {   // too many to draw as blocks: one track, filled by the fraction
                float r = Math.min(Glass.dp(UiKit.skin().m.radius), Math.max(Glass.dp(1), hh * 0.3f));
                p.setColor(rest);
                rf.set(0, 0, w, hh);
                cv.drawRoundRect(rf, r, r, p);
                float f = total > 0 ? Math.min(1f, done / (float) total) : 0f;
                if (f <= 0.001f) return;
                float fw = Math.max(hh, w * f);
                if (UiKit.RTL) rf.set(w - fw, 0, w, hh); else rf.set(0, 0, fw, hh);
                p.setColor(fill);
                cv.drawRoundRect(rf, r, r, p);
                return;
            }
            float bw = (w - gap * (n - 1)) / n;
            float r = Math.min(Math.min(Glass.dp(UiKit.skin().m.radius), Math.max(Glass.dp(1), hh * 0.3f)), bw * 0.3f);
            for (int i = 0; i < n; i++) {
                // the first block is the one the reader meets first: on the right in Arabic
                float x = UiKit.RTL ? (w - bw - i * (bw + gap)) : (i * (bw + gap));
                p.setColor(i < done ? fill : rest);
                rf.set(x, 0, x + bw, hh);
                cv.drawRoundRect(rf, r, r, p);
            }
        }
        private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    }

    /**
     * A half ring: the same percentage as the full ring, drawn as a gauge over a shared baseline. It is the shape the
     * centred pair uses, because two full rings side by side read as one screen with the colour changed - a half ring
     * does not, even in one colour.
     */
    static final class Gauge extends View {
        final double frac;
        final String label;
        final int fill, track, ink;
        final float stroke;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        Gauge(Context c, double frac, String label, int fill, int track, int ink, float strokeDp) {
            super(c);
            this.frac = Math.max(0, Math.min(1, frac));
            this.label = label;
            this.fill = fill;
            this.track = track;
            this.ink = ink;
            this.stroke = strokeDp;
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), hgt = getHeight();
            float inset = dp(stroke) / 2f + dp(1);
            // a true circle, not an ellipse stretched to the box: the diameter is the smaller of the two sides
            float diam = Math.min(w - inset * 2f, (hgt - inset - dp(2)) * 2f);
            float left = (w - diam) / 2f, top = hgt - inset - diam / 2f;
            rf.set(left, top, left + diam, top + diam);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStrokeWidth(dp(stroke));
            p.setColor(track);
            cv.drawArc(rf, 180, 180, false, p);
            if (frac > 0.001) {
                p.setColor(fill);
                // the filled half grows from the side the reader starts on
                if (UiKit.RTL) cv.drawArc(rf, 0f, -(float) (180 * frac), false, p);
                else cv.drawArc(rf, 180f, (float) (180 * frac), false, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(ink);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(dp(13));
            p.setFakeBoldText(true);
            cv.drawText(label, w / 2f, hgt - dp(4), p);
        }
        private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    }

    /** The compact badge: the two figures in one small block, beside the row. */
    static View badge(MainActivity a, Attendance at) {
        String t = at.hasRoster() ? DataLayer.attendedOf(at) : "—";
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
