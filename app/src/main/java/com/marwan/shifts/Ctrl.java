package com.marwan.shifts;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

/**
 * Flat, zero-capsule control language driven by the active identity's LayoutSpec.
 * Every button, chip, segment, text field, switch track, and color swatch uses flat matte fills
 * with the look's own corners (6dp..28dp from the looks table), capped at 30% of the short side by Glass.Capped
 * so a large corner is a soft square and never a half-circle capsule.
 */
final class Ctrl {

    static final int SHIPPING = 0;
    static final int SQUIRCLE = 5;

    /** The chip corner and the control corner, each the look's own number from the looks table. */
    static int CORNER = 6, CTRL = 6;
    static int LANG = SQUIRCLE;
    static int RADIUS_CTL = -1, RADIUS_CHIP = -1;

    static boolean on() { return LANG != SHIPPING; }

    /** One number for both, for the callers that set a single corner: the look's two numbers come through corners(). */
    static void corner(int c) { corners(c, c); }

    /** The look's two corners: the chip's and the control's, each capped at 28dp by the table itself. */
    static void corners(int chip, int ctrl) {
        CORNER = Math.max(0, Math.min(28, chip));
        CTRL = Math.max(0, Math.min(28, ctrl));
    }

    private static LayoutSpec lay() { return LayoutSpec.at(UiKit.LAYOUT); }

    /**
     * The control corner: the look's own, uncapped here because {@link Glass.Capped} caps it at 30% of the control's
     * short side every time it is laid out, so a large corner is a soft square and never a capsule.
     */
    static int radius() { return RADIUS_CTL >= 0 ? RADIUS_CTL : CTRL; }

    /** The chip corner: the look's own, capped the same way by the shape that draws it. */
    static int chipRadius() { return RADIUS_CHIP >= 0 ? RADIUS_CHIP : CORNER; }

    /** 48dp in every layout: the owner's floor for a finger. The compact layout saves its room in padding and type. */
    static int pillHeight() { return 48; }
    static int pillPadH() { return lay().id == 3 ? 9 : 11; }
    static int pillPadV() { return lay().id == 3 ? 5 : 7; }
    static int pillText() { return lay().id == 3 ? UiKit.T_SMALL : UiKit.T_BODY; }
    static int actionHeight() { return 48; }
    static int actionPadH() { return lay().id == 3 ? 12 : 16; }
    static int actionPadV() { return lay().id == 3 ? 9 : 12; }
    static int trackW() { return lay().id == 3 ? 36 : 40; }
    static int trackH() { return lay().id == 3 ? 20 : 22; }

    /** Borders appear only when the active identity requires them (e.g. Ink 1dp, AMOLED 1dp, High Contrast 2dp). */
    static boolean bordered() { return UiKit.cardBorderDp() > 0; }

    static int borderDp() { return Math.max(1, UiKit.cardBorderDp()); }

    /**
     * A fill with the look's corner, capped by the box it is drawn on: {@link Glass.Capped} clamps the radius to 30% of
     * the short side every time it is laid out (and keeps a square box a circle). The cap is the box's, not a number
     * written here - a fixed ceiling is what let a 55x132 tab carry a 30px corner and read as a pill.
     */
    private static GradientDrawable flatBox(int fill, int radiusDp, boolean withBorder) {
        GradientDrawable g = new Glass.Capped(0.3f);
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
                : UiKit.AMOLED ? UiKit.WELL_AMOLED : UiKit.al(0x1E, 0xFFFFFF);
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
        int offFill = UiKit.LIGHT ? UiKit.skin().s2 : (UiKit.AMOLED ? UiKit.WELL_AMOLED_OFF : UiKit.al(0x16, 0xFFFFFF));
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
        GradientDrawable tile = new Glass.Capped(0.3f);
        tile.setColor(colour);
        tile.setCornerRadius(Glass.dp(tileR));
        // a black square on a true-black look is a square you cannot see: it carries its own hairline, always, not
        // only when it is the chosen one
        if (((colour >> 16) & 0xFF) < 0x28 && ((colour >> 8) & 0xFF) < 0x28 && (colour & 0xFF) < 0x28)
            tile.setStroke(Math.max(1, Glass.dp(1)), UiKit.skin().line);
        if (!selected) return tile;
        GradientDrawable ring = new Glass.Capped(0.3f);
        ring.setColor(0);
        ring.setCornerRadius(Glass.dp(tileR + 1));
        ring.setStroke(Math.max(2, Glass.dp(2)), UiKit.skin().txt);
        LayerDrawable l = new LayerDrawable(new Drawable[]{tile, ring});
        l.setLayerInset(0, Glass.dp(3), Glass.dp(3), Glass.dp(3), Glass.dp(3));
        return l;
    }
}
