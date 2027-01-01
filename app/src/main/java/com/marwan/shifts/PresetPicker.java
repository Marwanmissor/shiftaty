package com.marwan.shifts;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The six themes as pictures, two to a row: each card is drawn on the theme's own ground, in its own colours, with the
 * parts that make it that theme - how it draws today's shift, how it draws a day, and the bar at the bottom. A name
 * and a swatch would say "another colour", and the colour is the smaller half of what changes.
 *
 * One tap takes the whole theme, colours and shape, on the side (day or night) the phone is on. The card he is on
 * carries a check.
 */
final class PresetPicker {

    private PresetPicker() {}

    /** The six cards, in the order the families are saved in. */
    static View grid(MainActivity a) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        int per = a.getResources().getConfiguration().screenWidthDp < 340 ? 1 : 2;
        for (int i = 0; i < UiKit.FAMILIES.length; i += per) {
            LinearLayout row = new LinearLayout(a);
            for (int j = i; j < i + per; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                if (j > i) lp.setMarginStart(a.dp(10));
                row.addView(card(a, j), lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            if (i > 0) rlp.topMargin = a.dp(10);
            col.addView(row, rlp);
        }
        return col;
    }

    /** The palette a family's card is drawn in: the side on the phone now, so the card is what the tap will give. */
    static int side(int family) {
        UiKit.Family f = UiKit.FAMILIES[family];
        return MainActivity.LIGHT ? f.day : f.night;
    }

    static View card(MainActivity a, final int family) {
        UiKit.Skin k = UiKit.skinFor(a, side(family), LayoutSpec.ALL[family]);
        // the mark is what is stored, not what this run happens to have drawn
        boolean on = Selection.of(a).family == family && Shape.of(a).layout == family;

        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(k.bg);
        bg.setCornerRadius(a.dp(Math.min(16, k.spec.cardRadius)));
        bg.setStroke(a.dp(on ? 2 : 1), on ? k.acc : UiKit.al(0x38, k.txt));
        c.setBackground(bg);
        int pad = a.dp(10);
        c.setPadding(pad, pad, pad, a.dp(6));
        c.addView(shift(a, family, k), new LinearLayout.LayoutParams(-1, a.dp(58)));
        c.addView(days(a, family, k), gap(a, 8, a.dp(30)));
        c.addView(bar(a, k), gap(a, 8, a.dp(10)));

        LinearLayout name = new LinearLayout(a);
        name.setGravity(Gravity.CENTER_VERTICAL);
        name.setMinimumHeight(a.dp(36));
        TextView t = a.tv(Presets.ALL[family].name(), UiKit.T_BODY, k.txt, on);
        t.setMaxLines(1);
        if (android.os.Build.VERSION.SDK_INT >= 26)
            t.setAutoSizeTextTypeUniformWithConfiguration(9, UiKit.T_BODY, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        name.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (on) name.addView(new Glyphs.Icon(a, Glyphs.CHECK, k.acc), new LinearLayout.LayoutParams(a.dp(16), a.dp(16)));
        c.addView(name, new LinearLayout.LayoutParams(-1, -2));

        c.setTag("preset-" + family);
        c.setSelected(on);
        c.setContentDescription(Presets.ALL[family].name());
        c.setOnClickListener(v -> { a.animNext = false; a.pickLook(family); });
        a.pressFx(c);
        return c;
    }

    private static LinearLayout.LayoutParams gap(MainActivity a, int top, int h) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, h);
        p.topMargin = a.dp(top);
        return p;
    }

    /** Today's shift, small, in this theme's own build. */
    private static View shift(MainActivity a, int face, UiKit.Skin k) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int hc = a.PALETTE[0];
        switch (face) {
            case Face.GLASS:
                ground(a, r, k, k.card, 14);
                r.addView(lines(a, k.txt, k.muted), new LinearLayout.LayoutParams(0, -2, 1));
                r.addView(ring(a, k), new LinearLayout.LayoutParams(a.dp(34), a.dp(34)));
                break;
            case Face.INK: {
                r.setOrientation(LinearLayout.VERTICAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.addView(block(a, k.muted, 1), size(a, 26, 3, 0));
                r.addView(block(a, k.txt, 1), new LinearLayout.LayoutParams(-1, a.dp(13)));
                ((LinearLayout.LayoutParams) r.getChildAt(1).getLayoutParams()).topMargin = a.dp(7);
                r.addView(block(a, hc, 0), gap(a, 8, a.dp(3)));
                break;
            }
            case Face.EMERALD: {
                ground(a, r, k, UiKit.solidFor(k, k.acc), 10);
                int ink = UiKit.inkOnSolid(UiKit.solidFor(k, k.acc));
                r.addView(lines(a, ink, UiKit.al(0xB0, ink)), new LinearLayout.LayoutParams(0, -2, 1));
                break;
            }
            case Face.SAND: {
                ground(a, r, k, k.card, 12);
                r.addView(block(a, k.txt, 2), size(a, 20, 12, 0));
                View p1 = new View(a), p2 = new View(a);
                p1.setBackground(new Face.Perforation(k.muted));
                p2.setBackground(new Face.Perforation(k.muted));
                r.addView(p1, new LinearLayout.LayoutParams(0, a.dp(2), 1));
                r.addView(block(a, hc, 3), size(a, 18, 20, 3));
                r.addView(p2, new LinearLayout.LayoutParams(0, a.dp(2), 1));
                r.addView(block(a, k.txt, 2), size(a, 20, 12, 0));
                break;
            }
            case Face.CONTRAST:
                ground(a, r, k, k.card, 6);
                ((GradientDrawable) r.getBackground()).setStroke(a.dp(2), k.txt);
                r.addView(lines(a, k.txt, k.txt), new LinearLayout.LayoutParams(0, -2, 1));
                break;
            default:
                ground(a, r, k, k.card, 12);
                r.addView(block(a, hc, 8), size(a, 34, 34, 0));
                View l = lines(a, k.txt, k.muted);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMarginStart(a.dp(8));
                r.addView(l, lp);
        }
        return r;
    }

    private static void ground(MainActivity a, LinearLayout r, UiKit.Skin k, int fill, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(a.dp(radius));
        r.setBackground(g);
        r.setPadding(a.dp(9), a.dp(6), a.dp(9), a.dp(6));
    }

    private static LinearLayout.LayoutParams size(MainActivity a, int w, int h, int side) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(a.dp(w), a.dp(h));
        p.setMarginStart(a.dp(side));
        p.setMarginEnd(a.dp(side));
        return p;
    }

    private static View block(MainActivity a, int colour, int radius) {
        View v = new View(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(colour);
        g.setCornerRadius(a.dp(radius));
        v.setBackground(g);
        return v;
    }

    /** A name over a caption, as two bars of ink. */
    private static View lines(MainActivity a, int strong, int quiet) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.addView(block(a, strong, 2), new LinearLayout.LayoutParams(-1, a.dp(8)));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(a.dp(44), a.dp(5));
        q.topMargin = a.dp(7);
        c.addView(block(a, quiet, 2), q);
        return c;
    }

    private static View ring(MainActivity a, UiKit.Skin k) {
        Glass.Ring r = new Glass.Ring(a, 65, 0, 100, false, "", "");
        r.arcColor = k.acc;
        r.inkColor = k.txt;
        r.trackColor = UiKit.al(0x22, k.acc);
        r.setLayoutParams(new LinearLayout.LayoutParams(a.dp(34), a.dp(34)));
        return r;
    }

    /** Four days of a month: a shift, a day off, another hospital's shift, and today. */
    private static View days(MainActivity a, int face, UiKit.Skin k) {
        LinearLayout row = new LinearLayout(a);
        int[] hc = {a.PALETTE[0], 0, a.PALETTE[1], a.PALETTE[0]};
        String[] code = {"D", "", "N", "N"};
        for (int i = 0; i < 4; i++) {
            boolean shift = hc[i] != 0;
            TextView t = a.tv(code[i], 11, !shift ? k.muted : face == Face.GLASS ? UiKit.inkOnSolid(hc[i])
                    : Face.codeInk(face, k, hc[i], false), true);
            t.setGravity(Gravity.CENTER);
            t.setIncludeFontPadding(false);
            t.setMaxLines(1);
            if (face == Face.GLASS) {
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(shift ? hc[i] : UiKit.al(0x14, k.txt));
                if (i == 3) g.setStroke(a.dp(2), k.acc);
                t.setBackground(g);
            } else t.setBackground(new Face.Day(face, k, shift ? hc[i] : k.muted, 0, shift, i == 3));
            LinearLayout cell = new LinearLayout(a);
            cell.setGravity(Gravity.CENTER);
            cell.addView(t, new LinearLayout.LayoutParams(face == Face.INK ? -1 : a.dp(30), a.dp(30)));
            row.addView(cell, new LinearLayout.LayoutParams(0, -1, 1));
        }
        return row;
    }

    /** The bar at the bottom: a tray with air around it, a card across the page, or a bare line of icons. */
    private static View bar(MainActivity a, UiKit.Skin k) {
        LinearLayout hold = new LinearLayout(a);
        hold.setGravity(Gravity.CENTER);
        LinearLayout tray = new LinearLayout(a);
        tray.setGravity(Gravity.CENTER_VERTICAL);
        boolean bare = k.spec.nav == LayoutSpec.NavBarMode.TRANSPARENT_FLAT;
        boolean floats = k.spec.nav == LayoutSpec.NavBarMode.FLOATING_FLAT;
        GradientDrawable g = new GradientDrawable();
        g.setColor(bare ? 0 : k.card);
        if (!bare) g.setStroke(a.dp(1), UiKit.al(0x30, k.txt));
        g.setCornerRadius(a.dp(floats ? 4 : 0));
        tray.setBackground(g);
        for (int i = 0; i < 4; i++) {
            LinearLayout c = new LinearLayout(a);
            c.setGravity(Gravity.CENTER);
            // a 4dp bar: a 2dp corner was exactly half its short side, which is the pill he asked to be rid of. The
            // corner comes down to 1dp so the bar stays a bar at every font size
            c.addView(block(a, i == 0 ? k.acc : UiKit.al(0x66, k.muted), 1), new LinearLayout.LayoutParams(a.dp(i == 0 ? 14 : 6), a.dp(4)));
            tray.addView(c, new LinearLayout.LayoutParams(0, -1, 1));
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -1);
        if (floats) p.setMargins(a.dp(14), 0, a.dp(14), 0);
        hold.addView(tray, p);
        return hold;
    }
}
