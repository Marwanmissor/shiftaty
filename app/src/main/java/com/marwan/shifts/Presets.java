package com.marwan.shifts;

/**
 * The presets the picker offers: a pairing of a palette, a layout and a meter arrangement, so two presets are never
 * the same shape in a different colour.
 *
 * Six are the arrangements the user named. The seventh is mine: a strip of segments, one per shift in the roster,
 * filled as he attends them - the only one of the seven that says how much is left without printing a number. It
 * takes the paper palette and the ruled layout so it does not repeat another preset's shape.
 */
final class Presets {

    private Presets() {}

    static final class Preset {
        final String name;
        final int theme;          // the day theme id; the night side follows the family
        final int layout;         // LayoutSpec index
        final LayoutSpec.MeterStyle meter;
        final int corner;         // the control and chip corner this look draws with
        Preset(String name, int theme, int layout, LayoutSpec.MeterStyle meter, int corner) {
            this.name = name; this.theme = theme; this.layout = layout; this.meter = meter; this.corner = corner;
        }
    }

    static final Preset[] ALL = {
            new Preset("زجاج سائل", UiKit.THEME_GLASS_DAY, 0, LayoutSpec.MeterStyle.RING, 6),
            new Preset("حبر", UiKit.THEME_INK, 2, LayoutSpec.MeterStyle.BARS, 2),
            new Preset("زمردي", UiKit.THEME_EMERALD, 1, LayoutSpec.MeterStyle.PAIR_SIDE, 12),
            new Preset("حجر رملي", UiKit.THEME_SANDSTONE, 1, LayoutSpec.MeterStyle.COMPACT, 4),
            new Preset("زيتون", UiKit.THEME_CLINICAL, 0, LayoutSpec.MeterStyle.PAIR_CENTER, 14),
            new Preset("أسود نقي", UiKit.THEME_AMOLED, 3, LayoutSpec.MeterStyle.RING, 0),
            new Preset("شرايط", UiKit.THEME_PAPER, 2, LayoutSpec.MeterStyle.SEGMENTS, 8),
    };

    /** The preset the phone is on, by its palette and its shape, or the first when nothing matches. */
    static Preset current(int family, Shape shape) {
        for (Preset p : ALL)
            if (Selection.familyOf(p.theme) == family && p.layout == shape.layout && p.meter == shape.meter) return p;
        return ALL[0];
    }

    /** Applies the shape half of a preset. The palette is the activity's own theme, set when it is opened. */
    static void applyShape(MainActivity a, Preset p) {
        Shape shape = new Shape(p.layout, p.meter);
        shape.apply();
        Ctrl.corner(p.corner);
        shape.save(a.sp);
        UiKit.applyTheme(a, p.theme);
    }
}
