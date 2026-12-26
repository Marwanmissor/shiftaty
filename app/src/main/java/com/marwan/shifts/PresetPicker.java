package com.marwan.shifts;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The seven presets as pictures: one card each, drawn on the preset's own ground, in its own card colour, with the
 * shape it really draws - the same rings, gauges, bars and strips the Today screen builds, at a smaller size. A name
 * and a colour swatch would tell him nothing about the difference between the side pair and the centred pair, which is
 * the whole point of the presets.
 *
 * The card he is on carries a check and the word for it, so a man upgrading sees that his look is one of the seven and
 * not something he loses.
 */
final class PresetPicker {

    private PresetPicker() {}

    /** The seven cards, in the order Presets.ALL keeps them. */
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
        boolean on = UiKit.METER == p.meter && UiKit.LAYOUT == p.layout;

        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(sw[0]);
        bg.setCornerRadius(a.dp(UiKit.soft(18)));
        c.setBackground(bg);
        a.edge(bg, on ? 2 : 1, on ? sw[2] : UiKit.al(0x38, sw[3]));
        c.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(9));

        c.addView(preview(a, p, sw), new LinearLayout.LayoutParams(-1, a.dp(76)));

        LinearLayout name = new LinearLayout(a);
        name.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = a.tv(p.name, UiKit.T_SMALL, sw[3], on);
        name.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (on) {
            TextView now = a.tv(a.sp.getString("presetNowLabel", "عليه الآن"), UiKit.T_MICRO, sw[2], true);
            name.addView(now, new LinearLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(a.dp(14), a.dp(14));
            ilp.setMarginStart(a.dp(4));
            name.addView(new Glyphs.Icon(a, Glyphs.CHECK, sw[2]), ilp);
        }
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = a.dp(7);
        c.addView(name, nlp);
        c.setTag("preset-" + index);
        return c;
    }

    /** The preset's card, small: its shape, then the rows under it, in its own colours. */
    static View preview(MainActivity a, Presets.Preset p, int[] sw) {
        LinearLayout mini = new LinearLayout(a);
        mini.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable mb = new GradientDrawable();
        mb.setColor(sw[1]);
        mb.setCornerRadius(a.dp(UiKit.corner(14)));
        mini.setBackground(mb);
        mini.setPadding(a.dp(9), a.dp(9), a.dp(9), a.dp(9));
        mini.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout shape = new LinearLayout(a);
        shape.setGravity(Gravity.CENTER);
        shape.setOrientation(LinearLayout.HORIZONTAL);
        int fill = sw[2], track = UiKit.al(0x22, sw[2]);
        switch (p.meter) {
            case RING: shape.addView(ring(a, 0.27, fill, 38)); break;
            case PAIR_SIDE: shape.addView(ring(a, 0.27, fill, 27)); shape.addView(ring(a, 0.45, fill, 27)); break;
            case PAIR_CENTER:
                shape.addView(new HospitalMeter.Gauge(a, 0.27, a.numLoc(27) + "%", fill, track, sw[3], 4),
                        new LinearLayout.LayoutParams(a.dp(46), a.dp(26)));
                shape.addView(new HospitalMeter.Gauge(a, 0.45, a.numLoc(45) + "%", fill, track, sw[3], 4),
                        new LinearLayout.LayoutParams(a.dp(46), a.dp(26)));
                break;
            case BARS:
                shape.setOrientation(LinearLayout.VERTICAL);
                shape.addView(new HospitalMeter.Bar(a, 0.27, fill, track, 5),
                        barLp(a, 0.55f));
                shape.addView(new HospitalMeter.Bar(a, 0.45, fill, track, 5), barLp(a, 0.8f));
                break;
            case SEGMENTS:
                shape.addView(new HospitalMeter.Strip(a, 3, 11, fill, track, 8), barLp(a, 0.85f));
                break;
            default:
                shape.addView(pill(a, a.numLoc(3) + " من " + a.numLoc(11), fill, Glass.solidBox(8, UiKit.al(0x22, fill), 0, 0)));
                shape.addView(pill(a, a.numLoc(5) + " من " + a.numLoc(11), fill, Glass.solidBox(8, UiKit.al(0x22, fill), 0, 0)));
        }
        mini.addView(shape, new LinearLayout.LayoutParams(-1, 0, 1));
        mini.addView(bar(a, sw[3], 0xE6), rowLp(a, 5));
        mini.addView(bar(a, sw[4], 0x99), rowLp(a, 4));
        return mini;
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
        GradientDrawable d = new GradientDrawable();
        d.setColor(UiKit.al(alpha, color));
        d.setCornerRadius(a.dp(3));
        v.setBackground(d);
        return v;
    }

    static View ring(MainActivity a, double frac, int color, int dp) {
        Glass.Ring r = new Glass.Ring(a, frac * 100, 0, 100, false, a.numLoc(Math.round(frac * 100)) + "%", "");
        r.arcColor = color;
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
