package com.marwan.shifts;

/**
 * Six complete app identities (1-to-1 with UiKit.FAMILIES 0..5).
 * Picking an identity transforms the entire app: palette, page topology, bottom nav bar,
 * hospital progress meter, corners, border weight, spacing density, and typography ladder.
 */
final class Presets {

    private Presets() {}

    static final class Preset {
        final int family;          // index in UiKit.FAMILIES (0..5)
        final int theme;           // day theme id in UiKit.THEME_TABLE
        final int layout;          // LayoutSpec.ALL index (0..5)
        final LayoutSpec.MeterStyle meter;
        final int corner;          // flat control corner in dp
        final String arTag, enTag; // short architectural subtitle shown on the picker card

        Preset(int family, int theme, int layout, LayoutSpec.MeterStyle meter, int corner, String arTag, String enTag) {
            this.family = family; this.theme = theme; this.layout = layout;
            this.meter = meter; this.corner = corner; this.arTag = arTag; this.enTag = enTag;
        }

        /** Localized identity name, always matching UiKit.THEME_NAME. */
        String name() {
            String n = UiKit.THEME_NAME[UiKit.norm(theme)];
            return n != null && n.length() > 0 ? n : (Loc.en ? enTag : arTag);
        }

        /** Architectural description of what this identity changes beyond colors. */
        String subtitle() { return Loc.en ? enTag : arTag; }
    }

    static final Preset[] ALL = {
            new Preset(0, UiKit.THEME_GLASS_DAY, 0, LayoutSpec.MeterStyle.RING, 8,
                    "لوحة فلات · بار شفاف · حلقة", "Flat panel · Transparent bar · Ring"),
            new Preset(1, UiKit.THEME_INK, 1, LayoutSpec.MeterStyle.BARS, 2,
                    "صفحة مسطّرة · حواف حادة · أشرطة", "Ruled editorial · Sharp 2dp · Bars"),
            new Preset(2, UiKit.THEME_EMERALD, 2, LayoutSpec.MeterStyle.PAIR_SIDE, 8,
                    "كروت منفصلة · بار عائم · حلقتان", "Stacked cards · Floating bar · Dual rings"),
            new Preset(3, UiKit.THEME_SANDSTONE, 3, LayoutSpec.MeterStyle.COMPACT, 4,
                    "مضغوط سريع · بار مدمج · شارة", "Compact grid · Docked bar · Badge"),
            new Preset(4, UiKit.THEME_AMOLED, 4, LayoutSpec.MeterStyle.SEGMENTS, 6,
                    "أسود نقي · إطار رفيع · شرايط شيفتات", "True black · 1dp frame · Shift strips"),
            new Preset(5, UiKit.THEME_HIGH_CONTRAST, 5, LayoutSpec.MeterStyle.PAIR_CENTER, 4,
                    "خط أكبر · إطار سميك · عدّاد نصف حلقة", "Boosted type · 2dp frame · Gauges"),
    };

    static Preset forFamily(int family) {
        return family >= 0 && family < ALL.length ? ALL[family] : ALL[0];
    }

    static Preset current(int family, Shape shape) {
        for (Preset p : ALL)
            if (p.family == family && p.layout == shape.layout && p.meter == shape.meter) return p;
        for (Preset p : ALL)
            if (p.layout == shape.layout && p.meter == shape.meter) return p;
        return forFamily(family);
    }

    /** Applies the full architectural shape of an identity without touching day/night/follow mode. */
    static void applyShape(MainActivity a, Preset p) {
        Shape shape = new Shape(p.layout, p.meter);
        shape.apply();
        Ctrl.corner(p.corner);
        shape.save(a.sp);
    }
}
