package com.marwan.shifts;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The six presets as pictures: one card each, drawn on the preset's own ground, in its own card colour, with the
 * shape it really draws - the same rings, gauges, bars and strips the Today screen builds, at a smaller size. A name
 * and a colour swatch would tell him nothing about the difference between the side pair and the centred pair, which is
 * the whole point of the presets.
 *
 * The card he is on carries a check and the word for it, so a man upgrading sees that his look is one of the six and
 * not something he loses.
 */
final class PresetPicker {

    private PresetPicker() {}

    /** The six cards, in the order Presets.ALL keeps them. */
    static View grid(MainActivity a) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < Presets.ALL.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            if (i > 0) lp.topMargin = a.dp(10);
            col.addView(card(a, Presets.ALL[i], i), lp);
        }
        return col;
    }

    static View card(MainActivity a, Presets.Preset p, int index) {
        int[] sw = UiKit.swatch(p.theme);
        // the mark is what is stored, not what this run happens to have drawn
        Shape cur = Shape.of(a);
        // the look's own family, the one the table declares, not familyOf(theme): twelve of the twenty looks preview in
        // a palette that is not one of the six families, so the lookup answered -1 and the tick never appeared on them
        boolean on = cur.meter == p.meter && cur.layout == p.layout
                && p.family == Selection.of(a).family;

        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(sw[0]);
        bg.setCornerRadius(a.dp(UiKit.themeAt(p.theme).m.radius));
        c.setBackground(bg);
        // the card's border is the look's own weight: a look that draws 2dp structural lines shows them here, and one
        // that draws none shows only the picker's quiet outline
        LayoutSpec lay = LayoutSpec.ALL[Math.max(0, Math.min(LayoutSpec.ALL.length - 1, p.layout))];
        int edgeDp = on ? Math.max(2, lay.flatBorders ? lay.borderDp : 1) : (lay.flatBorders ? lay.borderDp : 1);
        a.edge(bg, edgeDp, on ? sw[2] : UiKit.al(0x38, sw[3]));
        c.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(9));

        // the pair cards are taller: their meters carry the hospital's name under them, and a card too short to hold
        // the name would show a shape he does not get
        boolean pair = p.meter == LayoutSpec.MeterStyle.PAIR_SIDE || p.meter == LayoutSpec.MeterStyle.PAIR_CENTER;
        c.addView(preview(a, p, sw), new LinearLayout.LayoutParams(-1, a.dp(pair ? 100 : 84)));
        // and the bar the look draws, in miniature: the three modes are the difference between these cards that a name
        // alone cannot show
        c.addView(navStrip(a, lay, sw), rowLp(a, 6));

        LinearLayout name = new LinearLayout(a);
        name.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = a.tv(p.name(), UiKit.T_SMALL, sw[3], on);
        name.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (on) {
            // a check, not words: the words sat on top of the preset's own name in the first render
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(a.dp(15), a.dp(15));
            ilp.setMarginStart(a.dp(5));
            name.addView(new Glyphs.Icon(a, Glyphs.CHECK, sw[2]), ilp);
        }
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = a.dp(7);
        c.addView(name, nlp);
        c.setTag("preset-" + index);
        c.setOnClickListener(v -> {
            // and the same family here: -1 was refused by Selection and fell back to AMOLED, so tapping any of those
            // twelve looks moved the palette to black as well as the shape
            new Selection(p.family, Selection.of(a).mode).save(a.sp);
            Presets.applyShape(a, p);
            a.animNext = false;
            a.applySelection();
        });
        a.pressFx(c);
        return c;
    }

    /** The preset's card, small: its shape, then the rows under it, in its own colours. */
    /**
     * The corner a card's preview pills are drawn with: the preset's own pill corner, capped at 8 so a miniature stays
     * a miniature. A sharp look's card preview was as round as a soft one's, which is the one place he compares two
     * looks side by side.
     */
    static int previewPill(Presets.Preset p) { return Math.min(8, UiKit.themeAt(p.theme).m.radiusPill); }

    static View preview(MainActivity a, Presets.Preset p, int[] sw) {
        LinearLayout mini = new LinearLayout(a);
        mini.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable mb = new GradientDrawable();
        mb.setColor(sw[1]);
        mb.setCornerRadius(a.dp(UiKit.themeAt(p.theme).m.radiusSmall));
        mini.setBackground(mb);
        mini.setPadding(a.dp(9), a.dp(9), a.dp(9), a.dp(9));
        mini.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout shape = new LinearLayout(a);
        shape.setGravity(Gravity.CENTER);
        shape.setOrientation(LinearLayout.HORIZONTAL);
        int fill = sw[2], track = UiKit.al(0x22, sw[2]);
        switch (p.meter) {
            case RING: shape.addView(ring(a, 0.27, fill, sw[3], track, 38, true)); break;
            case PAIR_SIDE:
                shape.addView(cell(a, ring(a, 0.27, fill, sw[3], track, 34, true), name(a, sw, 0)));
                shape.addView(cell(a, ring(a, 0.45, fill, sw[3], track, 34, true), name(a, sw, 1)));
                break;
            case PAIR_CENTER: {
                HospitalMeter.Gauge g1 = new HospitalMeter.Gauge(a, 0.27, a.numLoc(27) + "%", fill, track, sw[3], 4);
                g1.setLayoutParams(new LinearLayout.LayoutParams(a.dp(56), a.dp(34)));
                HospitalMeter.Gauge g2 = new HospitalMeter.Gauge(a, 0.45, a.numLoc(45) + "%", fill, track, sw[3], 4);
                g2.setLayoutParams(new LinearLayout.LayoutParams(a.dp(56), a.dp(34)));
                shape.addView(cell(a, g1, name(a, sw, 0)));
                shape.addView(cell(a, g2, name(a, sw, 1)));
                break;
            }
            case BARS:
                // a bar in a column takes its height from the weight, so each bar sits in a row of its own and the
                // row's leftover width is the spacer: the lengths are what the two bars differ by
                shape.setOrientation(LinearLayout.VERTICAL);
                shape.addView(barRow(a, 0.27, 0.55f, fill, track));
                shape.addView(barRow(a, 0.45, 0.8f, fill, track));
                break;
            case SEGMENTS:
                shape.addView(new HospitalMeter.Strip(a, 3, 11, fill, track, 8),
                        new LinearLayout.LayoutParams(0, a.dp(9), 0.85f));
                break;
            default:
                // the miniature takes the capped shape: at the largest font a mini is taller than it is wide, and half
                // its height drew a pill inside a card that is itself a preview (his rule, 27 December)
                // the pair's own words, not a literal: «من» was the one Arabic word left in the English picker
                shape.addView(pill(a, Loc.f(R.string.stat_of, a.numLoc(3), a.numLoc(11)), fill,
                        new Glass.Soft(UiKit.al(0x22, fill), 0, 0)));
                shape.addView(pill(a, Loc.f(R.string.stat_of, a.numLoc(5), a.numLoc(11)), fill,
                        new Glass.Soft(UiKit.al(0x22, fill), 0, 0)));
        }
        mini.addView(shape, new LinearLayout.LayoutParams(-1, 0, 1));
        mini.addView(bar(a, sw[3], 0xE6), rowLp(a, 5));
        mini.addView(bar(a, sw[4], 0x99), rowLp(a, 4));
        return mini;
    }

    /**
     * The look's bottom bar, small: a transparent one is a rail with nothing under it, a docked one is a card across
     * the whole width with a hairline on top, and a floating one is a tray inset from both ends.
     */
    static View navStrip(MainActivity a, LayoutSpec lay, int[] sw) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tray = new LinearLayout(a);
        tray.setOrientation(LinearLayout.HORIZONTAL);
        tray.setGravity(Gravity.CENTER);
        int h = a.dp(lay.nav == LayoutSpec.NavBarMode.TRANSPARENT_FLAT ? 6 : 12);
        Glass.Capped bg = new Glass.Capped(0.3f);
        bg.setColor(lay.nav == LayoutSpec.NavBarMode.TRANSPARENT_FLAT ? UiKit.al(0x22, sw[2]) : UiKit.al(0x2E, sw[3]));
        bg.setCornerRadius(a.dp(Math.min(10, lay.chipRadius)));
        tray.setBackground(bg);
        // the accent block that marks the open tab
        View tab = new View(a);
        Glass.Capped mark = new Glass.Capped(0.3f);
        mark.setColor(sw[2]);
        mark.setCornerRadius(a.dp(Math.min(8, lay.chipRadius)));
        tab.setBackground(mark);
        tray.addView(tab, new LinearLayout.LayoutParams(a.dp(18), a.dp(lay.nav == LayoutSpec.NavBarMode.TRANSPARENT_FLAT ? 3 : 6)));
        if (lay.nav == LayoutSpec.NavBarMode.FLOATING_FLAT) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, h, 0.82f);
            lp.setMarginStart(a.dp(9));
            lp.setMarginEnd(a.dp(9));
            row.addView(tray, lp);
        } else {
            row.addView(tray, new LinearLayout.LayoutParams(-1, h));
        }
        return row;
    }

    /** The hospital's own name, as the real card writes it under its meter. */
    static TextView name(MainActivity a, int[] sw, int index) {
        java.util.List<Integer> hs = a.records();
        String t = index < hs.size() ? a.hospNameShort(hs.get(index)) : "";
        TextView v = a.tv(t, UiKit.T_MICRO, sw[4], false);
        v.setMaxLines(1);
        return v;
    }

    /** One meter with its hospital's name under it: the shape the real card draws, at this size. */
    static View cell(MainActivity a, View meter, TextView label) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(meter);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = a.dp(3);
        lp.setMarginStart(a.dp(5));
        lp.setMarginEnd(a.dp(5));
        c.addView(label, lp);
        return c;
    }

    /** One bar and the space it does not fill, so a bar shorter than the card reads as shorter. */
    static View barRow(MainActivity a, double frac, float widthFraction, int fill, int track) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // the bar has no height of its own: it draws inside whatever box it is given, so the row gives it one
        row.addView(new HospitalMeter.Bar(a, frac, fill, track, 5),
                new LinearLayout.LayoutParams(0, a.dp(5), widthFraction));
        row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f - widthFraction));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = a.dp(6);
        row.setLayoutParams(lp);
        return row;
    }

    static LinearLayout.LayoutParams barLp(MainActivity a, float widthFraction) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, widthFraction);
        lp.topMargin = a.dp(6);
        return lp;
    }

    static LinearLayout.LayoutParams rowLp(MainActivity a, int h) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, a.dp(h));
        lp.topMargin = a.dp(5);
        return lp;
    }

    static View bar(MainActivity a, int color, int alpha) {
        View v = new View(a);
        // the sample bar is five dp tall, so a three-dp corner was half its height and the bar came out as a capsule.
        // The capped shape reads the box as it draws, so the preview shows the look's corner and never a pill.
        v.setBackground(new Glass.Soft(UiKit.al(alpha, color), 0, 0));
        return v;
    }

    static View ring(MainActivity a, double frac, int color, int ink, int track, int dp, boolean label) {
        Glass.Ring r = new Glass.Ring(a, frac * 100, 0, 100, false,
                label ? a.numLoc(Math.round(frac * 100)) + "%" : "", "");
        r.arcColor = color;
        r.inkColor = ink;
        r.trackColor = track;
        r.setLayoutParams(new LinearLayout.LayoutParams(a.dp(dp), a.dp(dp)));
        return r;
    }

    static View pill(MainActivity a, String text, int ink, android.graphics.drawable.Drawable bg) {
        TextView v = a.tv(text, UiKit.T_MICRO, ink, true);
        v.setBackground(bg);
        v.setPadding(a.dp(6), a.dp(3), a.dp(6), a.dp(3));
        v.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginStart(a.dp(4));
        lp.setMarginEnd(a.dp(4));
        v.setLayoutParams(lp);
        return v;
    }
}
