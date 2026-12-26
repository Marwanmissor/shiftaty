package com.marwan.shifts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.ColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;

/**
 * The four control languages he is choosing between, and the one the app ships today.
 *
 * The app draws one family of control everywhere: a filled rounded rectangle with a gradient, a gloss pass and a lit
 * rim. It is the primary button, the segmented toggle, the unit chips, the colour swatches and the switch track, so
 * changing it changes every screen at once. This file holds that family's four alternatives, each defined as a set -
 * the primary action, the ordinary action, a chip with one selected, the segmented indicator, the field, the switch
 * and the swatch - so a language is judged on the whole set and not on one button.
 *
 * Nothing here runs unless {@link #LANG} is set away from {@link #SHIPPING}: the shipping tree keeps exactly the
 * drawing it has, and the only thing that turns a language on is the shot test that renders it. A language is a
 * drawing decision, not a setting: he picks one, and it is applied at these seams for the whole app.
 *
 * Every colour comes from the active theme (skin()) or from the colour the caller passed, through UiKit.solid(), so
 * a language works in every theme and never carries a colour of its own.
 */
final class Ctrl {

    /** What the app draws today: Glass.accent everywhere. The default, so an untouched build is unchanged. */
    static final int SHIPPING = 0;
    /** 1: one flat accent fill, no gradient, one radius, no elevation. */
    static final int SOLID = 1;
    /** 2: the accent at low opacity with accent ink; only the one committing action on a screen stays solid. */
    static final int TONAL = 2;
    /** 3: a 1.5dp accent outline with accent ink; a fill appears only while pressed. */
    static final int OUTLINE = 3;
    /** 4: an 8dp corner, a lower height, smaller labels, and selection shown by a bar instead of a fill. */
    static final int COMPACT = 4;
    /** 5: the one he picked, Gemini's Proposal 2, the Structured Squircle at 14dp: no capsule anywhere. */
    static final int SQUIRCLE = 5;

    static final String[] NAME = {"shipping", "solid", "tonal", "outline", "compact", "squircle"};

    /**
     * The corner he picked, in one place for the control and the chip: 6dp. The whole app reads it through radius()
     * and chipRadius(), so a chip, a button, a field and a switch cannot disagree.
     */
    static int CORNER = 6;

    /** The look he picked sets the corner; every control in the app reads it here. */
    static void corner(int c) { CORNER = Math.max(0, Math.min(24, c)); }

    // his pick: the Structured Squircle at 14dp. SHIPPING is still one edit away, and every seam reads this field
    static int LANG = SQUIRCLE;

    static boolean on() { return LANG != SHIPPING; }

    // ---------- the measurements a language owns ----------
    /**
     * The corner every control in this language uses. It was 20, which on a 36dp chip is half the height and reads as
     * a capsule - the shape he asked to be rid of (24 December). 16 keeps a control a rounded rectangle at every
     * height the app draws one, and stays under the card's own step so the two do not read as the same thing.
     */
    static int radius() { return RADIUS_CTL >= 0 ? RADIUS_CTL : LANG == COMPACT ? 8 : CORNER; }

    /**
     * The corner the shot test draws a candidate at, so three chip and button shapes can be put side by side before one
     * is chosen. -1 in the app: nothing but a test sets it.
     */
    static int RADIUS_CTL = -1, RADIUS_CHIP = -1;
    /**
     * A chip's corner, one step under a control's. A chip is 28 to 36dp tall, and at 16 its corner is more than half
     * its height, which reads as the capsule he asked to be rid of; 12 keeps a chip a rounded rectangle at every
     * height the app draws one (24 December).
     */
    static int chipRadius() { return RADIUS_CHIP >= 0 ? RADIUS_CHIP : LANG == COMPACT ? 8 : CORNER; }
    static int pillHeight() { return LANG == COMPACT ? 40 : LANG == SQUIRCLE ? 44 : 48; }
    static int pillPadH() { return LANG == COMPACT ? 9 : 11; }
    static int pillPadV() { return LANG == COMPACT ? 5 : 6; }
    static int pillText() { return LANG == COMPACT ? UiKit.T_SMALL : 14; }
    static int actionHeight() { return LANG == COMPACT ? 42 : LANG == SQUIRCLE ? 44 : 48; }
    static int actionPadH() { return LANG == COMPACT ? 12 : 16; }
    static int actionPadV() { return LANG == COMPACT ? 9 : 12; }
    static int trackW() { return LANG == COMPACT ? 34 : 40; }
    static int trackH() { return LANG == COMPACT ? 18 : 22; }

    // ---------- primitives ----------
    private static GradientDrawable box(int fill, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(Glass.dp(radiusDp));
        return g;
    }
    private static GradientDrawable box(int fill, int radiusDp, float strokeDp, int stroke) {
        GradientDrawable g = box(fill, radiusDp);
        if (stroke != 0 && strokeDp > 0 && UiKit.OUTLINES) g.setStroke(Math.max(1, Math.round(Glass.dp(strokeDp))), stroke);
        return g;
    }
    /** The grey a control takes when it is off: the same matte the app already uses, so an off state never moves. */
    private static int offFill() { return UiKit.LIGHT ? UiKit.OFF_FILL_LIGHT : UiKit.OFF_FILL_DARK; }
    private static int trackGrey() { return UiKit.LIGHT ? UiKit.TRACK_GREY_LIGHT : UiKit.TRACK_GREY_DARK; }

    // ---------- the committing action ----------
    /** The button that saves, confirms or commits: one per screen at most. */
    static Drawable primary(int colour) {
        int fill = UiKit.solid(colour);
        if (LANG == OUTLINE) return outlined(fill, radius());
        return box(fill, radius());
    }
    static int primaryInk(int colour) { return LANG == OUTLINE ? UiKit.solid(colour) : UiKit.inkOnSolid(UiKit.solid(colour)); }

    // ---------- an ordinary action ----------
    /** A button that opens something or moves the app on, but does not commit. */
    static Drawable action(int colour) {
        int fill = UiKit.solid(colour);
        switch (LANG) {
            case TONAL: return box(UiKit.al(0x24, fill), radius());
            case OUTLINE: return outlined(fill, radius());
            default: return box(fill, radius());
        }
    }
    static int actionInk(int colour) {
        switch (LANG) {
            case TONAL: return UiKit.legible(UiKit.solid(colour));
            case OUTLINE: return UiKit.solid(colour);
            default: return UiKit.inkOnSolid(UiKit.solid(colour));
        }
    }

    /** An outline that fills only while a finger is on it, which is the whole point of the outline language. */
    private static Drawable outlined(int fill, int radiusDp) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, box(fill, radiusDp));
        s.addState(new int[0], box(0, radiusDp, 1.5f, fill));
        return s;
    }

    // ---------- chips and the segmented toggle ----------
    /** A chip in this language: filled, tonal, outlined, or a label over a bar. Null means no background at all. */
    static Drawable pillBg(int colour, boolean selected) {
        int fill = UiKit.solid(colour);
        switch (LANG) {
            case SOLID:
                // a fill belongs to an action in this language: a selected chip is filled, but at a lower value than
                // the one committing action on the screen, so a sheet never carries three buttons of the same weight
                return selected ? box(UiKit.blend(fill, UiKit.skin().card, 0.30f), chipRadius())
                        : box(0, chipRadius(), 1, UiKit.skin().line);
            case TONAL:
                // an unselected chip keeps a wash of neutral, so a row of six still reads as six controls and not as
                // six words: the accent is what marks the chosen one
                return selected ? box(UiKit.al(0x26, fill), chipRadius())
                        : box(UiKit.al(UiKit.LIGHT ? 0x0C : 0x22, UiKit.LIGHT ? 0x000000 : 0xFFFFFF), chipRadius());
            case OUTLINE:
                // the theme's hairline is too pale to say «this is a control» on the light themes: an unselected chip
                // takes the muted ink at half strength, which is still a line and not a fill
                return selected ? box(0, chipRadius(), 1.5f, fill) : box(0, chipRadius(), 1, UiKit.al(0x66, UiKit.skin().muted));
            case SQUIRCLE:
                // Proposal 2: no capsule anywhere. The chosen chip is the accent fill, the rest are a surface fill
                // behind a hairline, and both take the same 14dp corner as the committing action and the cards
                return selected ? box(fill, chipRadius())
                        : box(UiKit.LIGHT ? UiKit.PANEL_LIGHT : UiKit.PANEL_DARK, chipRadius(), 1, UiKit.skin().line);
            case COMPACT: {
                // no pill, and the chosen one is marked by the bar under its label rather than by a fill; the cell
                // itself stays a cell, faintly, so a row of six still reads as six controls
                int cell = UiKit.al(UiKit.LIGHT ? 0x0A : 0x1E, UiKit.LIGHT ? 0x000000 : 0xFFFFFF);
                if (!selected) return box(cell, 8);
                LayerDrawable l = new LayerDrawable(new Drawable[]{box(UiKit.al(0x14, fill), 8), new Underline(fill, Glass.dp(2))});
                return l;
            }
            default:
                return null;
        }
    }
    static int pillInk(int colour, boolean selected) {
        int fill = UiKit.solid(colour);
        switch (LANG) {
            case SOLID: return selected ? UiKit.inkOnSolid(UiKit.blend(fill, UiKit.skin().card, 0.30f)) : UiKit.skin().txt;
            case TONAL: return selected ? UiKit.legible(fill) : UiKit.skin().muted;
            case OUTLINE: return selected ? fill : UiKit.skin().txt;
            case SQUIRCLE: return selected ? UiKit.inkOnSolid(fill) : UiKit.skin().txt;
            case COMPACT: return selected ? fill : UiKit.skin().muted;
            default: return 0;
        }
    }

    // ---------- the segmented control ----------
    /** The track the segments sit in. */
    static Drawable segTrack() {
        switch (LANG) {
            case SOLID: return box(UiKit.skin().card, CORNER, 1, UiKit.skin().line);
            case TONAL: return box(UiKit.al(0x10, 0x000000), CORNER);
            case OUTLINE: return box(0, CORNER, 1.5f, UiKit.skin().line);
            // a field is a well, not a white panel on a white card: with the outline off the panel colour was the
            // card's own, so the hour and minute fields in «مخصص» read as two words in the sentence (his voice note
            // of 24 December). The fill is deeper than the card, so the box is a box without a line
            case SQUIRCLE: return UiKit.OUTLINES
                    ? box(UiKit.LIGHT ? UiKit.PANEL_LIGHT : UiKit.PANEL_DEEP_DARK, radius(), 1, UiKit.skin().line)
                    : box(UiKit.al(UiKit.LIGHT ? 0x1F : 0x66, 0x000000), radius());
            case COMPACT: return box(UiKit.skin().card, 8, 1, UiKit.skin().line);
            default: return null;
        }
    }
    /** The chosen segment's indicator: a block in a solid or outlined track, a soft block when tonal, a bar when compact. */
    static Drawable segLens(int colour) {
        int fill = UiKit.solid(colour);
        switch (LANG) {
            case TONAL: return box(UiKit.al(0x33, fill), Math.max(2, CORNER - 2));
            case COMPACT: return new Underline(fill, Glass.dp(2.5f));
            // the chosen cell of a segmented control takes the same corner as everything else, a step inside its track
            default: return box(fill, Math.max(2, CORNER - 2));
        }
    }
    static int segInk(int colour, boolean selected) {
        if (!selected) return UiKit.skin().muted;
        switch (LANG) {
            case TONAL: return UiKit.legible(UiKit.solid(colour));
            case COMPACT: return UiKit.solid(colour);
            default: return UiKit.inkOnSolid(UiKit.solid(colour));
        }
    }

    // ---------- a text field ----------
    static Drawable fieldBg() {
        int tint = UiKit.al(UiKit.LIGHT ? 0x12 : 0x40, 0x000000);
        switch (LANG) {
            case SOLID: return box(tint, 14, 1, UiKit.skin().line);
            case TONAL: return box(UiKit.al(UiKit.LIGHT ? 0x0C : 0x2C, 0x000000), 14);
            case OUTLINE: return box(0, 14, 1.5f, UiKit.skin().line);
            // a field is a well, not a white panel on a white card: with the outline off the panel colour was the
            // card's own, so the hour and minute fields in «مخصص» read as two words in the sentence (his voice note
            // of 24 December). The fill is deeper than the card, so the box is a box without a line
            case SQUIRCLE: return UiKit.OUTLINES
                    ? box(UiKit.LIGHT ? UiKit.PANEL_LIGHT : UiKit.PANEL_DEEP_DARK, radius(), 1, UiKit.skin().line)
                    : box(UiKit.al(UiKit.LIGHT ? 0x1F : 0x66, 0x000000), radius());
            case COMPACT: return box(tint, 8);
            default: return null;
        }
    }

    // ---------- the switch ----------
    static Drawable trackBg(int colour, boolean on) {
        int fill = UiKit.solid(colour);
        switch (LANG) {
            case SOLID: return on ? box(fill, 11) : box(trackGrey(), 11);
            case TONAL: return on ? box(UiKit.al(0x99, fill), 11) : box(UiKit.al(UiKit.LIGHT ? 0x30 : 0x60, UiKit.LIGHT ? 0x000000 : 0xFFFFFF), 11);
            case OUTLINE: return on ? box(0, 11, 1.5f, fill) : box(0, 11, 1.5f, UiKit.skin().line);
            case COMPACT: return on ? box(fill, 4) : box(trackGrey(), 4);
            // the squircle was never added here, so every switch in the app got a null track: a white knob on
            // nothing, and only its position said on or off
            case SQUIRCLE: return on ? box(fill, radius()) : box(trackGrey(), radius());
            default: return on ? box(fill, 11) : box(trackGrey(), 11);
        }
    }
    static int knobInk(int colour, boolean on) {
        if (!on) return UiKit.THUMB;
        return LANG == OUTLINE ? UiKit.solid(colour) : UiKit.THUMB;
    }

    // ---------- the colour swatch ----------
    /** A hospital's colour: the dot itself, and how this language marks the one that is chosen. */
    static Drawable swatch(int colour, boolean selected) {
        if (LANG == SQUIRCLE) {
            // Proposal 2 draws the hospital's colour as a tile, not a dot: a rounded square at the control corner,
            // and the chosen one wears a ring so the colour itself never changes
            GradientDrawable tile = new GradientDrawable();
            tile.setColor(colour);
            // 24dp tile, 6dp corner: at 10dp the corner swallowed the side and the tile read as a circle, which is
            // the one thing the decision rules out
            tile.setCornerRadius(Glass.dp(6));
            if (!selected) return tile;
            GradientDrawable ring = new GradientDrawable();
            ring.setColor(0);
            ring.setCornerRadius(Glass.dp(7));
            ring.setStroke(Math.max(1, Glass.dp(1.5f)), UiKit.skin().acc);
            LayerDrawable l = new LayerDrawable(new Drawable[]{tile, ring});
            l.setLayerInset(0, Glass.dp(3), Glass.dp(3), Glass.dp(3), Glass.dp(3));
            return l;
        }
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(colour);
        if (!selected) return dot;
        switch (LANG) {
            case SOLID:
            case COMPACT:
                dot.setStroke(Math.max(1, Glass.dp(2)), UiKit.skin().acc);
                return dot;
            case TONAL: {
                dot.setStroke(Math.max(1, Glass.dp(3)), UiKit.al(0x66, colour));
                return dot;
            }
            default: {
                // an outlined ring with a gap: the dot stays the dot, and the ring says which one is chosen
                GradientDrawable ring = new GradientDrawable();
                ring.setShape(GradientDrawable.OVAL);
                ring.setColor(0);
                ring.setStroke(Math.max(1, Glass.dp(1.5f)), UiKit.solid(colour));
                LayerDrawable l = new LayerDrawable(new Drawable[]{dot, ring});
                l.setLayerInset(0, Glass.dp(3), Glass.dp(3), Glass.dp(3), Glass.dp(3));
                return l;
            }
        }
    }

    /** A selection drawn as a bar under the label instead of a fill: the compact language's only selection mark. */
    static final class Underline extends Drawable {
        final int colour; final float barH;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Underline(int colour, float barH) { this.colour = colour; this.barH = barH; }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            p.setColor(colour);
            float h = Math.max(2, barH);
            // the bar is inset from the cell so it reads as the label's own underline and not as a rule across the row
            float inset = b.width() * 0.14f;
            c.drawRoundRect(b.left + inset, b.bottom - h, b.right - inset, b.bottom, h / 2f, h / 2f, p);
        }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
