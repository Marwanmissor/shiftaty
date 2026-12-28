package com.marwan.shifts;

/**
 * The twenty looks of the release plan, one entry per row of the looks table of 26 December, in its order: look #1 is
 * index 0 and look #20 is index 19, and the index is what a saved shape stores.
 *
 * A look pairs the architecture ({@link LayoutSpec}: page topology, nav bar, meter, corners, spacing, type) with the
 * name and the side it was drawn on, and it previews in its own palette. The colour the app actually draws is the
 * family and the side the phone is on, so picking a look moves the shape and leaves the palette where he put it.
 *
 * The two names are the table's own, in its two languages. Code identifiers stay Latin.
 */
final class Presets {

    private Presets() {}

    static final class Preset {
        final int family;          // the palette family this look was drawn in, 0..5
        final int theme;           // the palette id its card previews in
        final int layout;          // the index into LayoutSpec.ALL, which is also this look's index
        final LayoutSpec.MeterStyle meter;
        final int corner;          // the chip corner, in dp
        final int ctrlCorner;      // the control corner, in dp
        final String arName, enName;   // the look's name, from the table
        final String arTag, enTag;     // what it changes beyond colour

        Preset(int family, int theme, int layout, LayoutSpec.MeterStyle meter, int corner, int ctrlCorner,
               String arName, String enName, String arTag, String enTag) {
            this.family = family; this.theme = theme; this.layout = layout;
            this.meter = meter; this.corner = corner; this.ctrlCorner = ctrlCorner;
            this.arName = arName; this.enName = enName; this.arTag = arTag; this.enTag = enTag;
        }

        /** The look's own name, in the language the app is in. */
        String name() { return Loc.en ? enName : arName; }

        /** What this look changes beyond its colours. */
        String subtitle() { return Loc.en ? enTag : arTag; }
    }

    static final Preset[] ALL = {
            /* 1  Calm Glass      نهاري  26/16/16 */
            new Preset(0, UiKit.THEME_GLASS_DAY, 0, LayoutSpec.MeterStyle.RING, 16, 16,
                    "زجاج هادئ", "Calm Glass", "كارت واحد · حلقة · بار عائم", "One panel · ring · floating bar"),
            /* 2  Ink             نهاري  6/6/6    */
            new Preset(1, UiKit.THEME_INK, 1, LayoutSpec.MeterStyle.BARS, 6, 6,
                    "حبر", "Ink", "مفتوح بفواصل · أشرطة · بار شفاف", "Ruled sheet · bars · transparent bar"),
            /* 3  Emerald         ليلي   18/12/16 */
            new Preset(2, UiKit.THEME_EMERALD_NIGHT, 2, LayoutSpec.MeterStyle.RING, 12, 16,
                    "زمردي", "Emerald", "كروت منفصلة · حلقة · بار ممتد", "Stacked cards · ring · docked bar"),
            /* 4  Sandstone       نهاري  20/12/16 */
            new Preset(3, UiKit.THEME_SANDSTONE, 3, LayoutSpec.MeterStyle.COMPACT, 12, 16,
                    "حجر رملي", "Sandstone", "كروت منفصلة · شارة · بار عائم", "Stacked cards · badge · floating bar"),
            /* 5  AMOLED          ليلي   16/10/14 */
            new Preset(4, UiKit.THEME_AMOLED, 4, LayoutSpec.MeterStyle.BARS, 10, 14,
                    "أسود نقي", "AMOLED", "كارت واحد · أشرطة · بار شفاف", "One panel · bars · transparent bar"),
            /* 6  High Contrast   ليلي   14/14/14 */
            new Preset(5, UiKit.THEME_HIGH_CONTRAST_NIGHT, 5, LayoutSpec.MeterStyle.RING, 14, 14,
                    "تباين عالٍ", "High Contrast", "كروت منفصلة · حلقة · بار ممتد", "Stacked cards · ring · docked bar"),
            /* 7  Panel           نهاري  22/14/16 */
            new Preset(0, UiKit.THEME_GLASS_DAY, 6, LayoutSpec.MeterStyle.COMPACT, 14, 16,
                    "لوحة واحدة", "Panel", "كارت واحد · شارة · بار عائم", "One panel · badge · floating bar"),
            /* 8  Ledger          نهاري  10/8/10  */
            new Preset(0, UiKit.THEME_PAPER, 7, LayoutSpec.MeterStyle.BARS, 8, 10,
                    "دفتر", "Ledger", "مفتوح بفواصل · أشرطة · بار شفاف", "Ruled sheet · bars · transparent bar"),
            /* 9  Drafting        نهاري  14/10/12 */
            new Preset(0, UiKit.THEME_SWISS, 8, LayoutSpec.MeterStyle.RING, 10, 12,
                    "مِرسَم", "Drafting", "مفتوح بفواصل · حلقة · بار عائم", "Ruled sheet · ring · floating bar"),
            /* 10 Horizon         ليلي   24/14/18 */
            new Preset(0, UiKit.THEME_NIGHTFIRST, 9, LayoutSpec.MeterStyle.COMPACT, 14, 18,
                    "أفق", "Horizon", "كروت منفصلة · شارة · بار عائم", "Stacked cards · badge · floating bar"),
            /* 11 Dockside        نهاري  16/10/14 */
            new Preset(0, UiKit.THEME_CARDBOARD, 10, LayoutSpec.MeterStyle.BARS, 10, 14,
                    "رصيف", "Dockside", "مفتوح بفواصل · أشرطة · بار ممتد", "Ruled sheet · bars · docked bar"),
            /* 12 Clinic          نهاري  20/12/16 */
            new Preset(0, UiKit.THEME_CLINICAL, 11, LayoutSpec.MeterStyle.RING, 12, 16,
                    "عيادة", "Clinic", "مفتوح بفواصل · حلقة · بار ممتد", "Ruled sheet · ring · docked bar"),
            /* 13 Enamel          ليلي   24/14/16 */
            new Preset(0, UiKit.THEME_TIMETABLE_NIGHT, 12, LayoutSpec.MeterStyle.COMPACT, 14, 16,
                    "مينا", "Enamel", "كارت واحد · شارة · بار عائم", "One panel · badge · floating bar"),
            /* 14 Olive           نهاري  18/12/14 */
            new Preset(2, UiKit.THEME_EMERALD, 13, LayoutSpec.MeterStyle.BARS, 12, 14,
                    "زيتون", "Olive", "كروت منفصلة · أشرطة · بار عائم", "Stacked cards · bars · floating bar"),
            /* 15 Violet Night    ليلي   22/14/16 */
            new Preset(0, UiKit.THEME_DUSK, 14, LayoutSpec.MeterStyle.RING, 14, 16,
                    "ليل بنفسجي", "Violet Night", "كروت منفصلة · حلقة · بار ممتد", "Stacked cards · ring · docked bar"),
            /* 16 Charcoal        ليلي   14/8/12  */
            new Preset(0, UiKit.THEME_DARK, 15, LayoutSpec.MeterStyle.COMPACT, 8, 12,
                    "فحم", "Charcoal", "مفتوح بفواصل · شارة · بار شفاف", "Ruled sheet · badge · transparent bar"),
            /* 17 Frost           نهاري  24/14/16 */
            new Preset(0, UiKit.THEME_DASH, 16, LayoutSpec.MeterStyle.BARS, 14, 16,
                    "ثلج", "Frost", "كارت واحد · أشرطة · بار عائم", "One panel · bars · floating bar"),
            /* 18 Brick           نهاري  18/12/14 */
            new Preset(0, UiKit.THEME_TIMETABLE, 17, LayoutSpec.MeterStyle.RING, 12, 14,
                    "طوب", "Brick", "مفتوح بفواصل · حلقة · بار ممتد", "Ruled sheet · ring · docked bar"),
            /* 19 Bureau          نهاري  12/8/10  */
            new Preset(0, UiKit.THEME_NIGHTFIRST_DAY, 18, LayoutSpec.MeterStyle.COMPACT, 8, 10,
                    "مكتب", "Bureau", "مفتوح بفواصل · شارة · بار ممتد", "Ruled sheet · badge · docked bar"),
            /* 20 Cotton          نهاري  28/18/18 */
            new Preset(0, UiKit.THEME_LIGHT, 19, LayoutSpec.MeterStyle.BARS, 18, 18,
                    "قُطن", "Cotton", "كروت منفصلة · أشرطة · بار شفاف", "Stacked cards · bars · transparent bar")
    };

    static Preset forFamily(int family) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, family))];
    }

    /**
     * The look a stored shape names. The shape's layout is the look's index, so the shape decides the look and the
     * meter it stored is the one the look draws: a stored pair that disagrees with the table reads as the table says,
     * because the table is the source and the pair is the record.
     */
    static Preset current(int family, Shape shape) {
        int i = shape == null ? LayoutSpec.DEFAULT : Math.max(0, Math.min(ALL.length - 1, shape.layout));
        return ALL[i];
    }

    /** The look whose architecture a saved layout index names. */
    static Preset at(int layout) { return current(0, new Shape(layout, null)); }

    /** Applies the whole architecture of a look without touching the palette or the day/night side. */
    static void applyShape(MainActivity a, Preset p) {
        Shape shape = new Shape(p.layout, p.meter);
        shape.apply();
        Ctrl.corners(p.corner, p.ctrlCorner);
        shape.save(a.sp);
    }
}
