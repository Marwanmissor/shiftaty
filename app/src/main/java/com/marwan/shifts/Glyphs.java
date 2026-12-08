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
    private Glyphs() {}

    static final int CYCLE = 0, COPY = 1, COMPARE = 2, SWAP = 3, WALLET = 4, UMBRELLA = 5,
            DOC = 6, PHONE = 7, SHARE = 8, SAVE = 9, PALETTE = 10, GEAR = 11, BUILDING = 12, CALENDAR = 13;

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
                default: { // GEAR
                    cv.drawCircle(12 * u, 12 * u, 3.4f * u, p);
                    for (int i = 0; i < 8; i++) {
                        double ang = Math.PI * 2 * i / 8;
                        float x1 = (float) (12 + Math.cos(ang) * 5.4), y1 = (float) (12 + Math.sin(ang) * 5.4);
                        float x2 = (float) (12 + Math.cos(ang) * 7.6), y2 = (float) (12 + Math.sin(ang) * 7.6);
                        cv.drawLine(x1 * u, y1 * u, x2 * u, y2 * u, p);
                    }
                    break;
                }
            }
            cv.restore();
        }
    }
}
