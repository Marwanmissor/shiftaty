package com.marwan.shifts;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * What a theme changes beyond its colours: the shape of a day, the order and build of the Today page, and the way the
 * tools are laid out.
 *
 * The six themes used to share one page and differ by palette and corner, so changing the theme recoloured the app
 * and left it the same app. Each theme now has a face of its own, and the face is read from the layout the theme
 * draws, never from the theme's name. Every face carries every feature: a face moves and redraws things, it never
 * drops one.
 *
 *   GLASS     round glass days, one panel, percentage rings beside each hospital
 *   INK       a printed page: a large headline for the shift, ruled lines and no cards
 *   EMERALD   solid square days, hospital rings side by side, the shift under a coloured band
 *   SAND      tabbed days, the shift as a ticket with its start and its end facing each other
 *   AMOLED    dark days with a line of the hospital's colour, the shift's code as a large block
 *   CONTRAST  filled days with heavy borders, the largest type, answers in two wide columns
 */
final class Face {

    private Face() {}

    static final int GLASS = 0, INK = 1, EMERALD = 2, SAND = 3, AMOLED = 4, CONTRAST = 5;

    /** The face of a look. The six themes are the first six rows; a later row takes the nearest of the six. */
    static int of(LayoutSpec s) {
        if (s == null) return AMOLED;
        if (s.id <= CONTRAST) return s.id;
        switch (s.surface) {
            case RULED_SHEET:   return INK;
            case STACKED_CARDS: return s.nav == LayoutSpec.NavBarMode.FLOATING_FLAT ? SAND : EMERALD;
            default:            return GLASS;
        }
    }

    /** The face on screen. */
    static int now() {
        UiKit.Skin k = UiKit.skin();
        return of(k == null ? null : k.spec);
    }

    /** True where the days are circles; everywhere else they are four-sided and their words get the whole width. */
    static boolean roundDays(int face) { return face == GLASS; }

    /** The ink of a day's number on this face's surface. */
    static int numberInk(int face, UiKit.Skin k, int colour, boolean shift) {
        if (shift && (face == EMERALD || face == CONTRAST)) return UiKit.inkOnSolid(colour);
        return k.txt;
    }

    /** The ink of the shift's code: the hospital's own colour where the surface is neutral, moved until it reads. */
    static int codeInk(int face, UiKit.Skin k, int colour, boolean rest) {
        if (rest) return face == EMERALD || face == CONTRAST || face == SAND || face == INK || face == AMOLED
                ? UiKit.readable(k.muted, surface(face, k, colour, false), k.txt, 4.5) : k.muted;
        if (face == EMERALD || face == CONTRAST) return UiKit.inkOnSolid(colour);
        return UiKit.readable(colour, surface(face, k, colour, true), k.txt, 4.5);
    }

    /** The flat colour a day stands on, for measuring ink against it. */
    static int surface(int face, UiKit.Skin k, int colour, boolean shift) {
        switch (face) {
            case EMERALD: case CONTRAST: return shift ? colour : k.card;
            case SAND:    return shift ? UiKit.blend(k.card, colour, 0.16f) : k.card;
            case AMOLED:  return shift ? UiKit.blend(k.card, k.txt, 0.07f) : k.card;
            default:      return k.card;
        }
    }

    /**
     * One day's surface. The same drawing serves the month grid, the week on Today and the theme picker, so a day
     * looks like itself wherever it is shown.
     */
    static final class Day extends Drawable {
        private final int face, colour, second;
        private final boolean shift, today;
        private final UiKit.Skin k;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final Path path = new Path();
        private int alpha = 255;

        /** {@code second} is the other hospital's colour on a day with two shifts, and 0 on a day with one. */
        Day(int face, UiKit.Skin k, int colour, int second, boolean shift, boolean today) {
            this.face = face; this.k = k; this.colour = colour; this.second = second;
            this.shift = shift; this.today = today;
        }

        private int ink(int c) { return alpha == 255 ? c : UiKit.al(Math.round(((c >>> 24) & 0xFF) * alpha / 255f), c); }

        /** The corner of a day on this face, never past 30% of the side. */
        private float corner(float side) {
            int dp = face == INK ? 0 : face == CONTRAST ? 4 : face == SAND ? 6 : 12;
            return Math.min(side * 0.3f, Glass.dp(dp));
        }

        @Override public void draw(Canvas c) {
            r.set(getBounds());
            float line = Math.max(1, Glass.dp(1)), side = Math.min(r.width(), r.height()), rad = corner(side);
            p.setStyle(Paint.Style.FILL);
            switch (face) {
                case INK: {
                    // a ruled page: a line under every day, and the hospital's colour laid on that line
                    p.setColor(ink(k.line));
                    c.drawRect(r.left, r.bottom - line, r.right, r.bottom, p);
                    if (shift) bar(c, r.left, r.right, r.bottom - Glass.dp(4), r.bottom, 0);
                    if (today) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(Glass.dp(2));
                        p.setColor(ink(k.txt));
                        c.drawRect(r.left + Glass.dp(1), r.top + Glass.dp(1), r.right - Glass.dp(1), r.bottom - Glass.dp(1), p);
                    }
                    return;
                }
                case SAND: {
                    p.setColor(ink(surface(face, k, colour, shift)));
                    c.drawRoundRect(r, rad, rad, p);
                    if (shift) {
                        // the tab on top of the card, cut to the card's own corners
                        path.reset();
                        path.addRoundRect(r, rad, rad, Path.Direction.CW);
                        c.save();
                        c.clipPath(path);
                        bar(c, r.left, r.right, r.top, r.top + Glass.dp(5), 0);
                        c.restore();
                    }
                    break;
                }
                case AMOLED: {
                    if (shift) {
                        p.setColor(ink(surface(face, k, colour, true)));
                        c.drawRoundRect(r, rad, rad, p);
                        float w = r.width() * 0.44f, y = r.bottom - Glass.dp(5);
                        bar(c, r.centerX() - w / 2, r.centerX() + w / 2, y - Glass.dp(3), y, Glass.dp(1));
                    }
                    break;
                }
                case CONTRAST:
                case EMERALD:
                default: {
                    if (shift && second != 0) {
                        path.reset();
                        path.addRoundRect(r, rad, rad, Path.Direction.CW);
                        c.save();
                        c.clipPath(path);
                        // the number keeps one ground to be read on: the two hospitals share the lower half only
                        c.drawColor(ink(UiKit.blend(k.card, k.txt, 0.08f)));
                        bar(c, r.left, r.right, r.centerY(), r.bottom, 0);
                        c.restore();
                    } else if (shift) {
                        p.setColor(ink(colour));
                        c.drawRoundRect(r, rad, rad, p);
                    } else if (face == EMERALD) {
                        p.setColor(ink(UiKit.al(0x0F, k.txt)));
                        c.drawRoundRect(r, rad, rad, p);
                    }
                    if (face == CONTRAST) stroke(c, Glass.dp(1), k.txt, rad);
                }
            }
            if (today) {
                // on a filled day the accent can be the fill's own neighbour, so a line of the card stands between them
                if (shift && (face == EMERALD || face == CONTRAST)) stroke(c, Glass.dp(4), k.card, rad);
                stroke(c, Glass.dp(2), face == CONTRAST ? k.txt : k.acc, rad);
            }
        }

        /** A bar of the day's colour, cut in two halves on a day that holds two hospitals. */
        private void bar(Canvas c, float l, float right, float t, float b, float round) {
            p.setStyle(Paint.Style.FILL);
            if (second == 0) {
                p.setColor(ink(colour));
                c.drawRoundRect(l, t, right, b, round, round, p);
                return;
            }
            float mid = (l + right) / 2f;
            p.setColor(ink(UiKit.RTL ? second : colour));
            c.drawRect(l, t, mid, b, p);
            p.setColor(ink(UiKit.RTL ? colour : second));
            c.drawRect(mid, t, right, b, p);
        }

        private void stroke(Canvas c, float w, int col, float rad) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
            p.setColor(ink(col));
            float h = w / 2f;
            c.drawRoundRect(r.left + h, r.top + h, r.right - h, r.bottom - h, Math.max(0, rad - h), Math.max(0, rad - h), p);
            p.setStyle(Paint.Style.FILL);
        }

        @Override public void setAlpha(int a) { alpha = a; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** The heavy line a section of the printed page hangs from. */
    static final class Rule extends Drawable {
        private final Paint p = new Paint();
        Rule(int colour) { p.setColor(colour); }
        @Override public void draw(Canvas c) {
            c.drawRect(getBounds().left, getBounds().top, getBounds().right, getBounds().top + Glass.dp(2), p);
        }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** The dashed line of the Sandstone ticket, between the start of the shift and its end. */
    static final class Perforation extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Perforation(int colour) { p.setColor(colour); }
        @Override public void draw(Canvas c) {
            float y = getBounds().exactCenterY(), d = Glass.dp(3), gap = Glass.dp(4);
            for (float x = getBounds().left; x + d <= getBounds().right; x += d + gap)
                c.drawRect(x, y - Glass.dp(1) / 2f, x + d, y + Glass.dp(1) / 2f, p);
        }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
