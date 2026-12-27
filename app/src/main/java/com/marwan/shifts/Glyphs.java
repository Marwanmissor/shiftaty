package com.marwan.shifts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * The app's icon set: plain single-tint line drawings on a 24x24 grid, no emoji and no coloured tiles.
 * One tint per icon keeps the tools grid calm and readable in both themes.
 */
final class Glyphs {
    /** Reused for every moon draw, so onDraw allocates nothing. Only the UI thread draws. */
    private static final Path MOON_CUT = new Path();
    private Glyphs() {}

    static final int CYCLE = 0, COPY = 1, COMPARE = 2, SWAP = 3, WALLET = 4, UMBRELLA = 5,
            DOC = 6, PHONE = 7, SHARE = 8, SAVE = 9, PALETTE = 10, GEAR = 11, BUILDING = 12, CALENDAR = 13,
            TARGET = 14, BELL = 15, DATABASE = 16, TRASH = 17, BACK = 18, CHECK = 19, CLOCK = 20, MOON = 21, PLUS = 22, QR = 23,
            BEADS = 24, TEAM = 25, CAMERA = 26, CHECKLIST = 27, BOOK = 28;

    static class Icon extends View {
        final int kind, color;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Path path = new Path();

        Icon(Context c, int kind, int color) {
            super(c);
            this.kind = kind;
            this.color = color;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            if (s <= 0) return;
            float u = s / 24f;
            cv.save();
            cv.translate((w - s) / 2f, (h - s) / 2f);
            p.setColor(color);
            p.setStrokeWidth(1.8f * u);
            switch (kind) {
                case CYCLE: {
                    r.set(4 * u, 5 * u, 20 * u, 19 * u);
                    cv.drawArc(r, 200, 250, false, p);
                    cv.drawArc(r, 20, 250, false, p);
                    // arrow heads at both ends
                    cv.drawLine(20 * u, 9.5f * u, 20 * u, 13.5f * u, p);
                    cv.drawLine(20 * u, 9.5f * u, 17.2f * u, 11f * u, p);
                    cv.drawLine(4 * u, 14.5f * u, 4 * u, 10.5f * u, p);
                    cv.drawLine(4 * u, 14.5f * u, 6.8f * u, 13f * u, p);
                    break;
                }
                case COPY: {
                    r.set(8.5f * u, 3.5f * u, 20.5f * u, 15.5f * u);
                    cv.drawRoundRect(r, 2.2f * u, 2.2f * u, p);
                    r.set(3.5f * u, 8.5f * u, 15.5f * u, 20.5f * u);
                    cv.drawRoundRect(r, 2.2f * u, 2.2f * u, p);
                    break;
                }
                case COMPARE: {
                    cv.drawCircle(10.5f * u, 10.5f * u, 6.2f * u, p);
                    cv.drawLine(15f * u, 15f * u, 20f * u, 20f * u, p);
                    cv.drawLine(7.5f * u, 8.6f * u, 13.5f * u, 8.6f * u, p);
                    cv.drawLine(7.5f * u, 12.2f * u, 11.6f * u, 12.2f * u, p);
                    break;
                }
                case SWAP: {
                    cv.drawLine(4 * u, 9 * u, 18 * u, 9 * u, p);
                    cv.drawLine(15f * u, 6 * u, 18 * u, 9 * u, p);
                    cv.drawLine(15f * u, 12 * u, 18 * u, 9 * u, p);
                    cv.drawLine(6 * u, 15 * u, 20 * u, 15 * u, p);
                    cv.drawLine(9 * u, 12 * u, 6 * u, 15 * u, p);
                    cv.drawLine(9 * u, 18 * u, 6 * u, 15 * u, p);
                    break;
                }
                case WALLET: {
                    r.set(3 * u, 6 * u, 21 * u, 18.5f * u);
                    cv.drawRoundRect(r, 3f * u, 3f * u, p);
                    cv.drawLine(3 * u, 10 * u, 21 * u, 10 * u, p);
                    cv.drawCircle(16.5f * u, 14.5f * u, 1.5f * u, p);
                    break;
                }
                case UMBRELLA: {
                    r.set(3 * u, 5 * u, 21 * u, 21 * u);
                    cv.drawArc(r, 180, 180, false, p);
                    cv.drawLine(12 * u, 14 * u, 12 * u, 19 * u, p);
                    r.set(12 * u, 17 * u, 16 * u, 21 * u);
                    cv.drawArc(r, 0, 90, false, p);
                    break;
                }
                case BOOK: {
                    // an open book: two pages meeting at the spine
                    cv.drawLine(12 * u, 6.2f * u, 12 * u, 19.4f * u, p);
                    path.reset();
                    path.moveTo(12 * u, 6.2f * u);
                    path.cubicTo(9.2f * u, 4.8f * u, 6 * u, 4.8f * u, 3.6f * u, 5.6f * u);
                    path.lineTo(3.6f * u, 18.6f * u);
                    path.cubicTo(6 * u, 17.8f * u, 9.2f * u, 17.8f * u, 12 * u, 19.2f * u);
                    path.close();
                    cv.drawPath(path, p);
                    path.reset();
                    path.moveTo(12 * u, 6.2f * u);
                    path.cubicTo(14.8f * u, 4.8f * u, 18 * u, 4.8f * u, 20.4f * u, 5.6f * u);
                    path.lineTo(20.4f * u, 18.6f * u);
                    path.cubicTo(18 * u, 17.8f * u, 14.8f * u, 17.8f * u, 12 * u, 19.2f * u);
                    path.close();
                    cv.drawPath(path, p);
                    break;
                }
                case DOC: {
                    path.reset();
                    path.moveTo(6 * u, 3.5f * u);
                    path.lineTo(14 * u, 3.5f * u);
                    path.lineTo(18 * u, 7.5f * u);
                    path.lineTo(18 * u, 20.5f * u);
                    path.lineTo(6 * u, 20.5f * u);
                    path.close();
                    cv.drawPath(path, p);
                    cv.drawLine(14 * u, 3.5f * u, 14 * u, 7.5f * u, p);
                    cv.drawLine(14 * u, 7.5f * u, 18 * u, 7.5f * u, p);
                    cv.drawLine(9 * u, 12 * u, 15 * u, 12 * u, p);
                    cv.drawLine(9 * u, 15.5f * u, 15 * u, 15.5f * u, p);
                    break;
                }
                case CALENDAR: {
                    r.set(3.5f * u, 5.5f * u, 20.5f * u, 20.5f * u);
                    cv.drawRoundRect(r, 3f * u, 3f * u, p);
                    cv.drawLine(3.5f * u, 10f * u, 20.5f * u, 10f * u, p);
                    cv.drawLine(8f * u, 3f * u, 8f * u, 7.5f * u, p);
                    cv.drawLine(16f * u, 3f * u, 16f * u, 7.5f * u, p);
                    cv.drawLine(8f * u, 14.5f * u, 8.1f * u, 14.5f * u, p);
                    cv.drawLine(12f * u, 14.5f * u, 12.1f * u, 14.5f * u, p);
                    cv.drawLine(16f * u, 14.5f * u, 16.1f * u, 14.5f * u, p);
                    break;
                }
                case BUILDING: {
                    r.set(4 * u, 4.5f * u, 20 * u, 20.5f * u);
                    cv.drawRoundRect(r, 2.4f * u, 2.4f * u, p);
                    cv.drawLine(12 * u, 8.5f * u, 12 * u, 15.5f * u, p);
                    cv.drawLine(8.5f * u, 12 * u, 15.5f * u, 12 * u, p);
                    break;
                }
                case PHONE: {
                    r.set(7 * u, 2.5f * u, 17 * u, 21.5f * u);
                    cv.drawRoundRect(r, 2.6f * u, 2.6f * u, p);
                    cv.drawLine(10.5f * u, 5 * u, 13.5f * u, 5 * u, p);
                    cv.drawCircle(12 * u, 18.6f * u, 0.9f * u, p);
                    break;
                }
                case SHARE: {
                    cv.drawLine(12 * u, 3.5f * u, 12 * u, 14.5f * u, p);
                    cv.drawLine(8.5f * u, 7 * u, 12 * u, 3.5f * u, p);
                    cv.drawLine(15.5f * u, 7 * u, 12 * u, 3.5f * u, p);
                    path.reset();
                    path.moveTo(5 * u, 12 * u);
                    path.lineTo(5 * u, 20.5f * u);
                    path.lineTo(19 * u, 20.5f * u);
                    path.lineTo(19 * u, 12 * u);
                    cv.drawPath(path, p);
                    break;
                }
                case SAVE: {
                    r.set(3.5f * u, 3.5f * u, 20.5f * u, 20.5f * u);
                    cv.drawRoundRect(r, 3f * u, 3f * u, p);
                    r.set(8 * u, 3.5f * u, 16 * u, 9 * u);
                    cv.drawRoundRect(r, 1.4f * u, 1.4f * u, p);
                    r.set(7 * u, 13 * u, 17 * u, 20.5f * u);
                    cv.drawRoundRect(r, 1.6f * u, 1.6f * u, p);
                    break;
                }
                case PALETTE: {
                    cv.drawCircle(12 * u, 12 * u, 8.4f * u, p);
                    p.setStyle(Paint.Style.FILL);
                    cv.drawCircle(9 * u, 9.5f * u, 1.3f * u, p);
                    cv.drawCircle(14.5f * u, 9f * u, 1.3f * u, p);
                    cv.drawCircle(9.5f * u, 14.5f * u, 1.3f * u, p);
                    p.setStyle(Paint.Style.STROKE);
                    break;
                }
                case TARGET: {
                    cv.drawCircle(12 * u, 12 * u, 7.4f * u, p);
                    cv.drawCircle(12 * u, 12 * u, 2.9f * u, p);
                    cv.drawLine(12 * u, 2.6f * u, 12 * u, 5.4f * u, p);
                    cv.drawLine(12 * u, 18.6f * u, 12 * u, 21.4f * u, p);
                    cv.drawLine(2.6f * u, 12 * u, 5.4f * u, 12 * u, p);
                    cv.drawLine(18.6f * u, 12 * u, 21.4f * u, 12 * u, p);
                    break;
                }
                case BELL: {
                    path.reset();
                    path.moveTo(5.5f * u, 17 * u);
                    path.lineTo(18.5f * u, 17 * u);
                    path.cubicTo(16.4f * u, 15f * u, 16.2f * u, 13f * u, 16.2f * u, 10.4f * u);
                    path.cubicTo(16.2f * u, 7.7f * u, 14.3f * u, 5.6f * u, 12 * u, 5.6f * u);
                    path.cubicTo(9.7f * u, 5.6f * u, 7.8f * u, 7.7f * u, 7.8f * u, 10.4f * u);
                    path.cubicTo(7.8f * u, 13f * u, 7.6f * u, 15f * u, 5.5f * u, 17 * u);
                    cv.drawPath(path, p);
                    cv.drawLine(12 * u, 3.4f * u, 12 * u, 5.6f * u, p);
                    r.set(10.2f * u, 18.6f * u, 13.8f * u, 21.4f * u);
                    cv.drawArc(r, 0, 180, false, p);
                    break;
                }
                case DATABASE: {
                    r.set(4.5f * u, 3.6f * u, 19.5f * u, 8.6f * u);
                    cv.drawOval(r, p);
                    r.set(4.5f * u, 6.1f * u, 19.5f * u, 11.1f * u);
                    cv.drawArc(r, 0, 180, false, p);
                    r.set(4.5f * u, 11.1f * u, 19.5f * u, 16.1f * u);
                    cv.drawArc(r, 0, 180, false, p);
                    cv.drawLine(4.5f * u, 8.6f * u, 4.5f * u, 16.1f * u, p);
                    cv.drawLine(19.5f * u, 8.6f * u, 19.5f * u, 16.1f * u, p);
                    r.set(4.5f * u, 16.1f * u, 19.5f * u, 21.1f * u);
                    cv.drawArc(r, 0, 180, false, p);
                    break;
                }
                case TRASH: {
                    cv.drawLine(4 * u, 7 * u, 20 * u, 7 * u, p);
                    path.reset();
                    path.moveTo(9.5f * u, 7 * u); path.lineTo(9.5f * u, 5.2f * u);
                    path.lineTo(14.5f * u, 5.2f * u); path.lineTo(14.5f * u, 7 * u);
                    cv.drawPath(path, p);
                    path.reset();
                    path.moveTo(6.5f * u, 7 * u); path.lineTo(7.6f * u, 20 * u);
                    path.lineTo(16.4f * u, 20 * u); path.lineTo(17.5f * u, 7 * u);
                    cv.drawPath(path, p);
                    cv.drawLine(10.5f * u, 10.5f * u, 10.5f * u, 16.5f * u, p);
                    cv.drawLine(13.5f * u, 10.5f * u, 13.5f * u, 16.5f * u, p);
                    break;
                }
                case BACK: {
                    // the way back points out of the screen in the language's own direction: right in Arabic, left in
                    // English. It was drawn pointing right in both, which reads as a forward arrow on an English back
                    // control, and the settings header was the one control on that screen that did not flip
                    path.reset();
                    if (Loc.rtl) {
                        path.moveTo(9 * u, 5.5f * u); path.lineTo(15.5f * u, 12 * u); path.lineTo(9 * u, 18.5f * u);
                    } else {
                        path.moveTo(15.5f * u, 5.5f * u); path.lineTo(9 * u, 12 * u); path.lineTo(15.5f * u, 18.5f * u);
                    }
                    cv.drawPath(path, p);
                    break;
                }
                case CHECK: {
                    path.reset();
                    path.moveTo(4.5f * u, 12.5f * u); path.lineTo(9.5f * u, 17.5f * u); path.lineTo(19.5f * u, 6.5f * u);
                    cv.drawPath(path, p);
                    break;
                }
                case CLOCK: {
                    cv.drawCircle(12 * u, 12 * u, 8.4f * u, p);
                    cv.drawLine(12 * u, 7.2f * u, 12 * u, 12 * u, p);
                    cv.drawLine(12 * u, 12 * u, 15.6f * u, 14.2f * u, p);
                    break;
                }
                case MOON: {
                    path.reset();
                    path.addCircle(12 * u, 12 * u, 7.6f * u, android.graphics.Path.Direction.CW);
                    MOON_CUT.reset();
                    MOON_CUT.addCircle(15.2f * u, 9.2f * u, 6.4f * u, android.graphics.Path.Direction.CW);
                    path.op(MOON_CUT, android.graphics.Path.Op.DIFFERENCE);
                    cv.drawPath(path, p);
                    break;
                }
                case BEADS: { // six beads on a ring with a tassel below
                    float[][] pts = {{12, 5}, {18.1f, 8.5f}, {18.1f, 15.5f}, {12, 19}, {5.9f, 15.5f}, {5.9f, 8.5f}};
                    for (float[] q : pts) cv.drawCircle(q[0] * u, q[1] * u, 1.9f * u, p);
                    cv.drawLine(12 * u, 20.9f * u, 12 * u, 22.5f * u, p);
                    break;
                }
                case TEAM: { // two figures, the second one behind
                    cv.drawCircle(9 * u, 8.5f * u, 3 * u, p);
                    r.set(3.5f * u, 12 * u, 14.5f * u, 21 * u);
                    cv.drawArc(r, 180, 180, false, p);
                    cv.drawLine(3.5f * u, 21 * u, 14.5f * u, 21 * u, p);
                    cv.drawCircle(17 * u, 9.5f * u, 2.3f * u, p);
                    r.set(14.5f * u, 13.5f * u, 21.5f * u, 19.5f * u);
                    cv.drawArc(r, 200, 140, false, p);
                    break;
                }
                case CAMERA: {
                    r.set(3 * u, 7 * u, 21 * u, 19.5f * u);
                    cv.drawRoundRect(r, 2.8f * u, 2.8f * u, p);
                    path.reset();
                    path.moveTo(8 * u, 7 * u); path.lineTo(9.5f * u, 4.6f * u);
                    path.lineTo(14.5f * u, 4.6f * u); path.lineTo(16 * u, 7 * u);
                    cv.drawPath(path, p);
                    cv.drawCircle(12 * u, 13.2f * u, 3.4f * u, p);
                    break;
                }
                case CHECKLIST: {
                    path.reset();
                    path.moveTo(3.5f * u, 6.8f * u); path.lineTo(5f * u, 8.3f * u); path.lineTo(7.6f * u, 5.5f * u);
                    cv.drawPath(path, p);
                    cv.drawLine(11 * u, 6.8f * u, 20.5f * u, 6.8f * u, p);
                    r.set(3.5f * u, 10.8f * u, 7.5f * u, 14.8f * u);
                    cv.drawRoundRect(r, 1f * u, 1f * u, p);
                    cv.drawLine(11 * u, 12.8f * u, 20.5f * u, 12.8f * u, p);
                    r.set(3.5f * u, 16.8f * u, 7.5f * u, 20.8f * u);
                    cv.drawRoundRect(r, 1f * u, 1f * u, p);
                    cv.drawLine(11 * u, 18.8f * u, 20.5f * u, 18.8f * u, p);
                    break;
                }
                case QR: {
                    for (int q = 0; q < 3; q++) {
                        float cx = (q == 1 ? 15 : 5) * u, cy = (q == 2 ? 15 : 5) * u;
                        cv.drawRect(cx - 3 * u, cy - 3 * u, cx + 3 * u, cy + 3 * u, p);
                        cv.drawRect(cx - 1.4f * u, cy - 1.4f * u, cx + 1.4f * u, cy + 1.4f * u, p);
                    }
                    p.setStyle(android.graphics.Paint.Style.FILL);
                    cv.drawCircle(15 * u, 15 * u, 1.6f * u, p);
                    p.setStyle(android.graphics.Paint.Style.STROKE);
                    break;
                }
                case PLUS: {
                    cv.drawLine(12 * u, 5 * u, 12 * u, 19 * u, p);
                    cv.drawLine(5 * u, 12 * u, 19 * u, 12 * u, p);
                    break;
                }
                default: { // GEAR: sliders, because a toothed ring next to the sun toggle reads as a second sun
                    cv.drawLine(4 * u, 7 * u, 20 * u, 7 * u, p);
                    cv.drawLine(4 * u, 12 * u, 20 * u, 12 * u, p);
                    cv.drawLine(4 * u, 17 * u, 20 * u, 17 * u, p);
                    p.setStyle(android.graphics.Paint.Style.FILL);
                    cv.drawCircle(9 * u, 7 * u, 2.1f * u, p);
                    cv.drawCircle(15 * u, 12 * u, 2.1f * u, p);
                    cv.drawCircle(8 * u, 17 * u, 2.1f * u, p);
                    p.setStyle(android.graphics.Paint.Style.STROKE);
                    break;
                }
            }
            cv.restore();
        }
    }
}
