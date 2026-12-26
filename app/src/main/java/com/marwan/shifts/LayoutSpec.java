package com.marwan.shifts;

/**
 * One layout, as data: the topology of the page, the ladder, the corners, the spacing and the bar. No colours here -
 * the palette is its own axis and the two meet only in {@link UiKit#skinFor}.
 *
 * The four rows are the work order's table (26 December). They were pinned before this in two places that could not
 * be asked: the five steps as literals in UiKit.applyTheme, and TodayScreen's own finals. Both read this now.
 */
final class LayoutSpec {

    /** How the page holds its sections. */
    enum SurfaceMode { SINGLE_PANEL, STACKED_CARDS, RULED_SHEET }
    /** How the bar at the bottom sits. */
    enum NavBarMode { FLOATING_CAPSULE, DOCKED_FLAT, TRANSPARENT_FLAT }
    /**
     * How a hospital's progress is drawn. Six shapes the user named, and one of mine.
     *
     * RING is the one the app has now: a ring on every hospital's row. BARS puts a full-width track under each row.
     * PAIR_SIDE and PAIR_CENTER show both hospitals' rings together, side by side or as two half rings. The stacked
     * pair was tried and dropped: he called it ugly, so the shape is gone rather than restyled.
     * centred in the card. COMPACT is a small badge. SEGMENTS is mine: a block per shift in the roster, filled as he
     * attends them, so the count is read without a number.
     */
    enum MeterStyle { RING, BARS, PAIR_SIDE, PAIR_CENTER, COMPACT, SEGMENTS }

    final int id;
    final SurfaceMode surface;
    final NavBarMode nav;
    /** display, title, body, small, micro, in that order: the five named steps every screen reads. */
    final int display, title, body, small, micro;
    final float lineMul;
    /** card, chip, control. */
    final int cardRadius, chipRadius, ctrlRadius;
    /** gutter, horizontal pad, vertical pad, gap between cards, gap between sections. */
    final int gutter, padX, padY, cardGap, sectionGap;
    /** the bar's height and its icon size. */
    final int navHeight, navIcon;

    private LayoutSpec(int id, SurfaceMode surface, NavBarMode nav,
                       int display, int title, int body, int small, int micro, float lineMul,
                       int cardRadius, int chipRadius, int ctrlRadius,
                       int gutter, int padX, int padY, int cardGap, int sectionGap,
                       int navHeight, int navIcon) {
        this.id = id; this.surface = surface; this.nav = nav;
        this.display = display; this.title = title; this.body = body; this.small = small; this.micro = micro;
        this.lineMul = lineMul;
        this.cardRadius = cardRadius; this.chipRadius = chipRadius; this.ctrlRadius = ctrlRadius;
        this.gutter = gutter; this.padX = padX; this.padY = padY; this.cardGap = cardGap; this.sectionGap = sectionGap;
        this.navHeight = navHeight; this.navIcon = navIcon;
    }

    static final LayoutSpec PANEL = new LayoutSpec(0, SurfaceMode.SINGLE_PANEL, NavBarMode.FLOATING_CAPSULE,
            25, 17, 14, 12, 10, 1.20f, 24, 14, 16, 18, 18, 16, 0, 16, 70, 22);
    static final LayoutSpec CARDS = new LayoutSpec(1, SurfaceMode.STACKED_CARDS, NavBarMode.FLOATING_CAPSULE,
            26, 18, 15, 12, 10, 1.26f, 20, 12, 16, 16, 16, 14, 12, 16, 74, 24);
    static final LayoutSpec EDITORIAL = new LayoutSpec(2, SurfaceMode.RULED_SHEET, NavBarMode.TRANSPARENT_FLAT,
            32, 19, 14, 12, 10, 1.20f, 12, 10, 12, 20, 18, 16, 0, 20, 66, 22);
    static final LayoutSpec LEDGER = new LayoutSpec(3, SurfaceMode.RULED_SHEET, NavBarMode.DOCKED_FLAT,
            27, 16, 13, 11, 9, 1.15f, 10, 8, 10, 14, 12, 10, 4, 12, 62, 20);

    static final LayoutSpec[] ALL = {PANEL, CARDS, EDITORIAL, LEDGER};

    static LayoutSpec at(int i) { return i >= 0 && i < ALL.length ? ALL[i] : PANEL; }

    /** The layout a family's preset stands for, before he chooses another: one table, one answer. */
    static LayoutSpec forFamily(int family) {
        switch (family) {
            case 1: return EDITORIAL;   // Ink
            case 2: return CARDS;       // Emerald
            case 3: return CARDS;       // Sandstone
            case 4: return PANEL;       // AMOLED
            case 5: return CARDS;       // High contrast
            default: return PANEL;      // Liquid Glass, the default, and anything unknown
        }
    }
}
