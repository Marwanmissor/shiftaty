package com.marwan.shifts;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

/**
 * Flat, zero-capsule control language driven by the active identity's LayoutSpec.
 * Every button, chip, segment, text field, switch track, and color swatch uses flat matte fills
 * with identity-defined sharp/soft-square corners (2dp..8dp) — never half-circle capsules.
 */
final class Ctrl {

    static final int SHIPPING = 0;
    static final int SQUIRCLE = 5;

    static int CORNER = 6;
    static int LANG = SQUIRCLE;
    static int RADIUS_CTL = -1, RADIUS_CHIP = -1;

    static boolean on() { return LANG != SHIPPING; }

    static void corner(int c) { CORNER = Math.max(0, Math.min(10, c)); }

    private static LayoutSpec lay() { return LayoutSpec.at(UiKit.LAYOUT); }

    /** Flat control corner, strictly capped <= 8dp so no control ever reads as a capsule. */
    static int radius() { return RADIUS_CTL >= 0 ? RADIUS_CTL : Math.min(8, lay().ctrlRadius); }

    /** Flat chip corner, strictly capped <= 6dp. */
    static int chipRadius() { return RADIUS_CHIP >= 0 ? RADIUS_CHIP : Math.min(6, lay().chipRadius); }

    static int pillHeight() { return lay().id == 3 ? 40 : 44; }
    static int pillPadH() { return lay().id == 3 ? 9 : 11; }
    static int pillPadV() { return lay().id == 3 ? 5 : 7; }
    static int pillText() { return lay().id == 3 ? UiKit.T_SMALL : UiKit.T_BODY; }
    static int actionHeight() { return lay().id == 3 ? 42 : 46; }
    static int actionPadH() { return lay().id == 3 ? 12 : 16; }
    static int actionPadV() { return lay().id == 3 ? 9 : 12; }
    static int trackW() { return lay().id == 3 ? 36 : 40; }
    static int trackH() { return lay().id == 3 ? 20 : 22; }

    /** Borders appear only when the active identity requires them (e.g. Ink 1dp, AMOLED 1dp, High Contrast 2dp). */
    static boolean bordered() { return UiKit.OUTLINES || lay().flatBorders; }

    static int borderDp() { return Math.max(1, lay().borderDp); }

    private static GradientDrawable flatBox(int fill, int radiusDp, boolean withBorder) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(Glass.dp(radiusDp));
        if (withBorder && bordered()) {
            g.setStroke(Math.max(1, Glass.dp(borderDp())), UiKit.skin().line);
        }
        return g;
    }

    private static int surfaceWell() {
        // Visible flat well in BOTH light and dark/AMOLED themes (fixes black-on-black invisible fields)
        return UiKit.LIGHT
                ? UiKit.al(0x14, 0x000000)
                : UiKit.AMOLED ? 0xFF171A21 : UiKit.al(0x1E, 0xFFFFFF);
    }

    private static int trackGrey() {
        return UiKit.LIGHT ? UiKit.TRACK_GREY_LIGHT : UiKit.TRACK_GREY_DARK;
    }

    // ---------- primary & secondary actions ----------
    static Drawable primary(int colour) {
        return flatBox(UiKit.solid(colour), radius(), false);
    }

    static int primaryInk(int colour) { return UiKit.inkOnSolid(UiKit.solid(colour)); }

    static Drawable action(int colour) {
        return flatBox(UiKit.solid(colour), radius(), false);
    }

    static int actionInk(int colour) { return UiKit.inkOnSolid(UiKit.solid(colour)); }

    // ---------- chips ----------
    static Drawable pillBg(int colour, boolean selected) {
        int fill = UiKit.solid(colour);
        if (selected) return flatBox(fill, chipRadius(), false);
        int offFill = UiKit.LIGHT ? UiKit.skin().s2 : (UiKit.AMOLED ? 0xFF14161B : UiKit.al(0x16, 0xFFFFFF));
        return flatBox(offFill, chipRadius(), true);
    }

    static int pillInk(int colour, boolean selected) {
        return selected ? UiKit.inkOnSolid(UiKit.solid(colour)) : UiKit.skin().txt;
    }

    // ---------- segmented control (flat tray + flat block indicator, zero capsule) ----------
    static Drawable segTrack() {
        return flatBox(surfaceWell(), radius(), true);
    }

    static Drawable segLens(int colour) {
        return flatBox(UiKit.solid(colour), Math.max(2, radius() - 2), false);
    }

    static int segInk(int colour, boolean selected) {
        return selected ? UiKit.inkOnSolid(UiKit.solid(colour)) : UiKit.skin().muted;
    }

    // ---------- text fields ----------
    static Drawable fieldBg() {
        return flatBox(surfaceWell(), radius(), true);
    }

    // ---------- flat switch track (rounded-rect 4dp, never capsule) ----------
    static Drawable trackBg(int colour, boolean on) {
        int r = Math.min(4, Math.max(2, chipRadius()));
        return flatBox(on ? UiKit.solid(colour) : trackGrey(), r, !on);
    }

    static int knobInk(int colour, boolean on) { return UiKit.THUMB; }

    // ---------- hospital color swatch (flat rounded square tile, zero circle) ----------
    static Drawable swatch(int colour, boolean selected) {
        int tileR = Math.min(4, Math.max(2, chipRadius()));
        GradientDrawable tile = new GradientDrawable();
        tile.setColor(colour);
        tile.setCornerRadius(Glass.dp(tileR));
        if (!selected) return tile;
        GradientDrawable ring = new GradientDrawable();
        ring.setColor(0);
        ring.setCornerRadius(Glass.dp(tileR + 1));
        ring.setStroke(Math.max(2, Glass.dp(2)), UiKit.skin().txt);
        LayerDrawable l = new LayerDrawable(new Drawable[]{tile, ring});
        l.setLayerInset(0, Glass.dp(3), Glass.dp(3), Glass.dp(3), Glass.dp(3));
        return l;
    }
}
