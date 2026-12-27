package com.marwan.shifts;

/**
 * Complete architectural layout for each of the 6 flat identities:
 * page topology, bottom navigation bar geometry, meter shape, flat borders, corners, spacing, and type scale.
 * Zero capsules anywhere: every corner is strictly a flat rounded-rect (2dp..12dp).
 */
final class LayoutSpec {

    /** How the Today & screen sections are organized. */
    enum SurfaceMode { SINGLE_PANEL, STACKED_CARDS, RULED_SHEET }

    /** How the bottom navigation bar is built (all strictly flat, zero capsules). */
    enum NavBarMode { TRANSPARENT_FLAT, DOCKED_FLAT, FLOATING_FLAT }

    /** Six distinct hospital progress meters, one per identity. */
    enum MeterStyle { RING, BARS, PAIR_SIDE, PAIR_CENTER, COMPACT, SEGMENTS }

    final int id;
    final SurfaceMode surface;
    final NavBarMode nav;
    /** display, title, body, small, micro, in sp. */
    final int display, title, body, small, micro;
    final float lineMul;
    /** card, chip, control corners in dp (flat rounded-rect only, max 12dp). */
    final int cardRadius, chipRadius, ctrlRadius;
    /** gutter, horizontal pad, vertical pad, gap between cards, gap between sections in dp. */
    final int gutter, padX, padY, cardGap, sectionGap;
    /** Bottom bar height and icon size in dp. */
    final int navHeight, navIcon;
    /** Whether this identity draws crisp flat borders (e.g. AMOLED 1dp, High Contrast 2dp) & horizontal rules. */
    final boolean flatBorders;
    final int borderDp;
    final boolean ruled;

    private LayoutSpec(int id, SurfaceMode surface, NavBarMode nav,
                       int display, int title, int body, int small, int micro, float lineMul,
                       int cardRadius, int chipRadius, int ctrlRadius,
                       int gutter, int padX, int padY, int cardGap, int sectionGap,
                       int navHeight, int navIcon, boolean flatBorders, int borderDp, boolean ruled) {
        this.id = id; this.surface = surface; this.nav = nav;
        this.display = display; this.title = title; this.body = body; this.small = small; this.micro = micro;
        this.lineMul = lineMul;
        this.cardRadius = cardRadius; this.chipRadius = chipRadius; this.ctrlRadius = ctrlRadius;
        this.gutter = gutter; this.padX = padX; this.padY = padY; this.cardGap = cardGap; this.sectionGap = sectionGap;
        this.navHeight = navHeight; this.navIcon = navIcon;
        this.flatBorders = flatBorders; this.borderDp = borderDp; this.ruled = ruled;
    }

    /** 0 — Clean Slate (الصافي): single unified flat panel, transparent flat bar, calm balanced spacing. */
    static final LayoutSpec PANEL = new LayoutSpec(
            0, SurfaceMode.SINGLE_PANEL, NavBarMode.TRANSPARENT_FLAT,
            24, 16, 14, 12, 10, 1.22f,
            12, 6, 8,
            16, 14, 14, 10, 14,
            66, 21, false, 0, true);

    /** 1 — Ink Editorial (الحبر): ruled architectural sheet, 2dp razor corners, docked flat bar, editorial display. */
    static final LayoutSpec EDITORIAL = new LayoutSpec(
            1, SurfaceMode.RULED_SHEET, NavBarMode.DOCKED_FLAT,
            30, 18, 14, 12, 10, 1.26f,
            2, 2, 2,
            18, 16, 14, 0, 18,
            62, 20, true, 1, true);

    /** 2 — Emerald Cards (الزمردي): stacked flat cards with breathing gaps, floating flat tray bar. */
    static final LayoutSpec CARDS = new LayoutSpec(
            2, SurfaceMode.STACKED_CARDS, NavBarMode.FLOATING_FLAT,
            24, 17, 14, 12, 10, 1.24f,
            10, 6, 8,
            16, 14, 14, 12, 14,
            66, 22, false, 0, false);

    /** 3 — Sandstone Compact (الحجر الرملي): high-density compact cards, docked compact bar, crisp 4dp corners. */
    static final LayoutSpec COMPACT = new LayoutSpec(
            3, SurfaceMode.STACKED_CARDS, NavBarMode.DOCKED_FLAT,
            22, 15, 13, 11, 9, 1.16f,
            6, 4, 4,
            12, 12, 10, 8, 10,
            58, 19, false, 0, false);

    /** 4 — AMOLED Black (أسود AMOLED): true black panel, crisp 1dp structural borders, docked black bar, zero motion. */
    static final LayoutSpec AMOLED_PANEL = new LayoutSpec(
            4, SurfaceMode.SINGLE_PANEL, NavBarMode.DOCKED_FLAT,
            24, 16, 14, 12, 10, 1.22f,
            8, 4, 6,
            14, 14, 12, 10, 14,
            62, 21, true, 1, true);

    /** 5 — High Contrast (تباين عالٍ): bold 2dp bordered cards, boosted typography (+2sp), docked bold-ruled bar. */
    static final LayoutSpec CONTRAST = new LayoutSpec(
            5, SurfaceMode.STACKED_CARDS, NavBarMode.DOCKED_FLAT,
            28, 19, 16, 14, 12, 1.30f,
            4, 4, 4,
            16, 16, 14, 12, 16,
            68, 23, true, 2, true);

    static final LayoutSpec[] ALL = {PANEL, EDITORIAL, CARDS, COMPACT, AMOLED_PANEL, CONTRAST};

    static LayoutSpec at(int i) { return i >= 0 && i < ALL.length ? ALL[i] : PANEL; }

    /** 1-to-1 architectural layout for each of the 6 families. */
    static LayoutSpec forFamily(int family) {
        return at(family);
    }
}
