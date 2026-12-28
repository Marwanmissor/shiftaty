package com.marwan.shifts;

/**
 * The twenty looks of the release plan, in the order of the looks table (look #1 is index 0, look #20 is index 19).
 * A look is the architecture and nothing else: the page topology, the bottom bar, the hospital meter, the three
 * corners, the spacing and the type ladder. The colour is the palette's, chosen separately as a family and a side, so
 * a look is drawn in whatever palette the phone is on and a palette change never moves the shape.
 *
 * The numbers come from the looks table of 26 December, one row per look: its layout, its meter, its nav bar and its
 * three corner values, in that order. Zero capsules anywhere: a corner is capped at 30% of the control's short side by
 * {@link Glass.Capped}, so a large corner reads as a soft square and never as a pill.
 *
 * Every index is for ever: a saved shape stores this index, so a look is only ever appended or replaced in place.
 */
final class LayoutSpec {

    /** How the Today & screen sections are organized: one panel, stacked cards, or a ruled sheet. */
    enum SurfaceMode { SINGLE_PANEL, STACKED_CARDS, RULED_SHEET }

    /** How the bottom navigation bar is built (all strictly flat, zero capsules). */
    enum NavBarMode { TRANSPARENT_FLAT, DOCKED_FLAT, FLOATING_FLAT }

    /** The hospital progress meter a look draws: a percentage ring, bars against the target, or a count badge. */
    enum MeterStyle { RING, BARS, PAIR_SIDE, PAIR_CENTER, COMPACT, SEGMENTS }

    /** The three spacing and type profiles the twenty looks are drawn from, so twenty rows stay readable as a table. */
    private static final int[] P = {10, 12, 14, 16, 24};   // single panel: calm, balanced
    private static final int[] R = {10, 12, 14, 18, 30};   // ruled sheet: an editorial display line
    private static final int[] S = {10, 12, 15, 17, 26};   // stacked cards: a step larger in the body

    final int id;
    final SurfaceMode surface;
    final NavBarMode nav;
    final MeterStyle meter;
    /** display, title, body, small, micro, in sp. */
    final int display, title, body, small, micro;
    final float lineMul;
    /** card, chip, control corners in dp, from the look's own row. */
    final int cardRadius, chipRadius, ctrlRadius;
    /** gutter, horizontal pad, vertical pad, gap between cards, gap between sections in dp. */
    final int gutter, padX, padY, cardGap, sectionGap;
    /** Bottom bar height and icon size in dp. */
    final int navHeight, navIcon;
    /** Whether this look draws crisp flat borders and horizontal rules. */
    final boolean flatBorders;
    final int borderDp;
    final boolean ruled;

    private LayoutSpec(int id, SurfaceMode surface, NavBarMode nav, MeterStyle meter,
                       int[] t, float lineMul,
                       int cardRadius, int chipRadius, int ctrlRadius,
                       int gutter, int padX, int padY, int cardGap, int sectionGap,
                       int navHeight, int navIcon, boolean flatBorders, int borderDp) {
        this.id = id; this.surface = surface; this.nav = nav; this.meter = meter;
        this.micro = t[0]; this.small = t[1]; this.body = t[2]; this.title = t[3]; this.display = t[4];
        this.lineMul = lineMul;
        this.cardRadius = cardRadius; this.chipRadius = chipRadius; this.ctrlRadius = ctrlRadius;
        this.gutter = gutter; this.padX = padX; this.padY = padY; this.cardGap = cardGap; this.sectionGap = sectionGap;
        this.navHeight = navHeight; this.navIcon = navIcon;
        this.flatBorders = flatBorders; this.borderDp = borderDp;
        this.ruled = surface == SurfaceMode.RULED_SHEET;
    }

    private static final int[] HC = {12, 14, 16, 20, 28};  // high contrast: every step a size up, and a looser line

    static final LayoutSpec[] ALL = {
            /* 1  زجاج هادئ Calm Glass      نهاري  كارت واحد مجمّع  حلقة      كبسولة عائمة  26 / 16 / 16 */
            new LayoutSpec(0, SurfaceMode.SINGLE_PANEL, NavBarMode.FLOATING_FLAT, MeterStyle.RING,
                    P, 1.22f, 26, 16, 16, 16, 14, 14, 10, 14, 66, 21, false, 0),
            /* 2  حبر Ink                    نهاري  مفتوح بفواصل      شريط + ٤/١١  مسطح شفاف    6 / 6 / 6   */
            new LayoutSpec(1, SurfaceMode.RULED_SHEET, NavBarMode.TRANSPARENT_FLAT, MeterStyle.BARS,
                    R, 1.26f, 6, 6, 6, 18, 16, 14, 0, 18, 62, 20, true, 1),
            /* 3  زمردي Emerald             ليلي   كروت منفصلة       حلقة      ممتد مسطح    18 / 12 / 16 */
            new LayoutSpec(2, SurfaceMode.STACKED_CARDS, NavBarMode.DOCKED_FLAT, MeterStyle.RING,
                    S, 1.24f, 18, 12, 16, 16, 14, 14, 12, 14, 66, 22, false, 0),
            /* 4  حجر رملي Sandstone        نهاري  كروت منفصلة       شارة ٤/١١  كبسولة عائمة  20 / 12 / 16 */
            new LayoutSpec(3, SurfaceMode.STACKED_CARDS, NavBarMode.FLOATING_FLAT, MeterStyle.COMPACT,
                    S, 1.24f, 20, 12, 16, 16, 14, 14, 12, 14, 66, 22, false, 0),
            /* 5  أسود نقي AMOLED           ليلي   كارت واحد مجمّع   شريط + ٤/١١  مسطح شفاف    16 / 10 / 14 */
            new LayoutSpec(4, SurfaceMode.SINGLE_PANEL, NavBarMode.TRANSPARENT_FLAT, MeterStyle.BARS,
                    P, 1.22f, 16, 10, 14, 14, 14, 12, 10, 14, 62, 21, true, 1),
            /* 6  تباين عالٍ High Contrast  ليلي   كروت منفصلة       حلقة      ممتد مسطح    14 / 14 / 14 */
            new LayoutSpec(5, SurfaceMode.STACKED_CARDS, NavBarMode.DOCKED_FLAT, MeterStyle.RING,
                    HC, 1.30f, 14, 14, 14, 16, 16, 14, 12, 16, 68, 23, true, 2),
            /* 7  لوحة واحدة Panel          نهاري  كارت واحد مجمّع   شارة ٤/١١  كبسولة عائمة  22 / 14 / 16 */
            new LayoutSpec(6, SurfaceMode.SINGLE_PANEL, NavBarMode.FLOATING_FLAT, MeterStyle.COMPACT,
                    P, 1.22f, 22, 14, 16, 16, 14, 14, 10, 14, 66, 21, false, 0),
            /* 8  دفتر Ledger               نهاري  مفتوح بفواصل      شريط + ٤/١١  مسطح شفاف    10 / 8 / 10 */
            new LayoutSpec(7, SurfaceMode.RULED_SHEET, NavBarMode.TRANSPARENT_FLAT, MeterStyle.BARS,
                    R, 1.26f, 10, 8, 10, 18, 16, 14, 0, 18, 62, 20, false, 0),
            /* 9  مِرسَم Drafting            نهاري  مفتوح بفواصل      حلقة      كبسولة عائمة  14 / 10 / 12 */
            new LayoutSpec(8, SurfaceMode.RULED_SHEET, NavBarMode.FLOATING_FLAT, MeterStyle.RING,
                    R, 1.26f, 14, 10, 12, 18, 16, 14, 0, 18, 62, 20, false, 0),
            /* 10 أفق Horizon               ليلي   كروت منفصلة       شارة ٤/١١  كبسولة عائمة  24 / 14 / 18 */
            new LayoutSpec(9, SurfaceMode.STACKED_CARDS, NavBarMode.FLOATING_FLAT, MeterStyle.COMPACT,
                    S, 1.24f, 24, 14, 18, 16, 14, 14, 12, 14, 66, 22, false, 0),
            /* 11 رصيف Dockside             نهاري  مفتوح بفواصل      شريط + ٤/١١  ممتد مسطح    16 / 10 / 14 */
            new LayoutSpec(10, SurfaceMode.RULED_SHEET, NavBarMode.DOCKED_FLAT, MeterStyle.BARS,
                    R, 1.26f, 16, 10, 14, 18, 16, 14, 0, 18, 62, 20, false, 0),
            /* 12 عيادة Clinic              نهاري  مفتوح بفواصل      حلقة      ممتد مسطح    20 / 12 / 16 */
            new LayoutSpec(11, SurfaceMode.RULED_SHEET, NavBarMode.DOCKED_FLAT, MeterStyle.RING,
                    R, 1.26f, 20, 12, 16, 18, 16, 14, 0, 18, 62, 20, false, 0),
            /* 13 مينا Enamel               ليلي   كارت واحد مجمّع   شارة ٤/١١  كبسولة عائمة  24 / 14 / 16 */
            new LayoutSpec(12, SurfaceMode.SINGLE_PANEL, NavBarMode.FLOATING_FLAT, MeterStyle.COMPACT,
                    P, 1.22f, 24, 14, 16, 16, 14, 14, 10, 14, 66, 21, false, 0),
            /* 14 زيتون Olive               نهاري  كروت منفصلة       شريط + ٤/١١  كبسولة عائمة  18 / 12 / 14 */
            new LayoutSpec(13, SurfaceMode.STACKED_CARDS, NavBarMode.FLOATING_FLAT, MeterStyle.BARS,
                    S, 1.24f, 18, 12, 14, 16, 14, 14, 12, 14, 66, 22, false, 0),
            /* 15 ليل بنفسجي Violet Night   ليلي   كروت منفصلة       حلقة      ممتد مسطح    22 / 14 / 16 */
            new LayoutSpec(14, SurfaceMode.STACKED_CARDS, NavBarMode.DOCKED_FLAT, MeterStyle.RING,
                    S, 1.24f, 22, 14, 16, 16, 14, 14, 12, 14, 66, 22, false, 0),
            /* 16 فحم Charcoal              ليلي   مفتوح بفواصل      شارة ٤/١١  مسطح شفاف    14 / 8 / 12 */
            new LayoutSpec(15, SurfaceMode.RULED_SHEET, NavBarMode.TRANSPARENT_FLAT, MeterStyle.COMPACT,
                    R, 1.26f, 14, 8, 12, 18, 16, 14, 0, 18, 62, 20, false, 0),
            /* 17 ثلج Frost                 نهاري  كارت واحد مجمّع   شريط + ٤/١١  كبسولة عائمة  24 / 14 / 16 */
            new LayoutSpec(16, SurfaceMode.SINGLE_PANEL, NavBarMode.FLOATING_FLAT, MeterStyle.BARS,
                    P, 1.22f, 24, 14, 16, 16, 14, 14, 10, 14, 66, 21, false, 0),
            /* 18 طوب Brick                 نهاري  مفتوح بفواصل      حلقة      ممتد مسطح    18 / 12 / 14 */
            new LayoutSpec(17, SurfaceMode.RULED_SHEET, NavBarMode.DOCKED_FLAT, MeterStyle.RING,
                    R, 1.26f, 18, 12, 14, 18, 16, 14, 0, 18, 62, 20, false, 0),
            /* 19 مكتب Bureau               نهاري  مفتوح بفواصل      شارة ٤/١١  ممتد مسطح    12 / 8 / 10 */
            new LayoutSpec(18, SurfaceMode.RULED_SHEET, NavBarMode.DOCKED_FLAT, MeterStyle.COMPACT,
                    R, 1.26f, 12, 8, 10, 18, 16, 14, 0, 18, 62, 20, false, 0),
            /* 20 قُطن Cotton               نهاري  كروت منفصلة       شريط + ٤/١١  مسطح شفاف    28 / 18 / 18 */
            new LayoutSpec(19, SurfaceMode.STACKED_CARDS, NavBarMode.TRANSPARENT_FLAT, MeterStyle.BARS,
                    S, 1.24f, 28, 18, 18, 16, 14, 14, 12, 14, 66, 22, false, 0)
    };

    /** The look a fresh install draws: AMOLED, look #5, index 4. */
    static final int DEFAULT = 4;

    /** The two looks that carry structural borders, named for the callers that ask about them. */
    static final LayoutSpec AMOLED_PANEL = ALL[DEFAULT], CONTRAST = ALL[5];

    /**
     * The floors the file of 26 December gives the high-contrast guard (work order 90, section 4). They are named here
     * once because two readers hold them: the look's own steps and the skin's Metrics. The file's small floor is 13;
     * this one is 14, because the batch-2 guard already held 14 and a step above a floor is not a fault.
     */
    static final int HC_MICRO = 12, HC_SMALL = 14, HC_BODY = 15, HC_NAV_ICON = 24, HC_BORDER_DP = 2;
    static final float HC_LINE_MUL = 1.25f;

    /** The same look with another bar: the guards' one way to change the bar without touching anything else. */
    LayoutSpec withNav(NavBarMode mode) {
        return new LayoutSpec(id, surface, mode, meter, new int[]{micro, small, body, title, display}, lineMul,
                cardRadius, chipRadius, ctrlRadius, gutter, padX, padY, cardGap, sectionGap,
                navHeight, navIcon, flatBorders, borderDp);
    }

    /**
     * The same look with the high-contrast floors applied, whatever look he picked: body at least 15, small at least
     * 14, micro at least 12, a nav icon at least 24dp, a line at least 1.25, a 2dp border and the bar docked flat. The
     * guard lives here because these are the look's own numbers; it is called once, from UiKit.skinFor, so no screen
     * has to know the palette is the loud one.
     */
    LayoutSpec contrastSafe() {
        int mi = Math.max(HC_MICRO, micro), sm = Math.max(HC_SMALL, small), bo = Math.max(HC_BODY, body);
        int ti = Math.max(title, bo), di = Math.max(display, ti);
        return new LayoutSpec(id, surface, NavBarMode.DOCKED_FLAT, meter,
                new int[]{mi, sm, bo, ti, di}, Math.max(HC_LINE_MUL, lineMul),
                cardRadius, chipRadius, ctrlRadius, gutter, padX, padY, cardGap, sectionGap,
                navHeight, Math.max(HC_NAV_ICON, navIcon), true, HC_BORDER_DP);
    }

    static LayoutSpec at(int i) { return i >= 0 && i < ALL.length ? ALL[i] : ALL[DEFAULT]; }

    /** The architecture of a family, kept for the callers that ask by family: a family draws the default look. */
    static LayoutSpec forFamily(int family) {
        return at(DEFAULT);
    }
}
