package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Three ways the picker could show him what a theme looks like before he picks it. All three keep the day/night
 * switch at the top as the only control that changes the side, keep the family order, and are drawn in the theme he
 * is on - only the miniatures carry another family's colours.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PickerDesignsTest {

    /** One family's colours, read from its own palette: background, card, accent, ink, quiet ink, line. */
    static int[] colours(int fam, boolean night) {
        UiKit.Theme th = UiKit.themeAt(night ? UiKit.FAMILIES[fam].night : UiKit.FAMILIES[fam].day);
        int[] p = th.pal;
        // every colour carries its own alpha in some rows: a transparent ink draws nothing at all
        return new int[]{opaque(p[0]), opaque(p[1]), opaque(p[2]), opaque(p[5]), opaque(p[6]), opaque(p[7])};
    }

    static int opaque(int c) { return c | 0xFF000000; }

    static GradientDrawable box(int fill, int stroke, int radius, MainActivity a) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(a.dp(radius));
        if (stroke != 0) d.setStroke(Math.max(1, a.dp(1)), stroke);
        return d;
    }

    static TextView label(MainActivity a, String s, int size, int colour, boolean bold) {
        TextView t = a.tv(s, size, colour, bold);
        t.setIncludeFontPadding(false);
        Loc.direction(t);
        return t;
    }

    /** The miniature: a card of that theme, with one sample shift on it and the accent doing one job. */
    static View mini(MainActivity a, int fam, boolean night, int height) {
        int[] c = colours(fam, night);
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(10), a.dp(9), a.dp(10), a.dp(9));
        card.setBackground(box(c[1], c[5], 12, a));
        // the sample shift: a line of text on the card, and the accent as the small mark beside it
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(a);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(c[2]);
        dot.setBackground(dg);
        row.addView(dot, new LinearLayout.LayoutParams(a.dp(9), a.dp(9)));
        View bar = new View(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(c[4]);
        bg.setCornerRadius(a.dp(3));
        bar.setBackground(bg);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, a.dp(6), 3);
        tl.setMarginStart(a.dp(7));
        row.addView(bar, tl);
        row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 2));
        // the row has to fill the card, or the weighted text inside it is measured to nothing and draws invisible
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        TextView sub = label(a, UiKit.KIND_NAME[0] + " · " + UiKit.KIND_NAME[1], 9, UiKit.readable(c[4], c[1], c[3], 4.5), false);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = a.dp(6);
        card.addView(sub, sl);
        // the accent as a chip, so the family's own accent is visible and not only its background
        LinearLayout chipRow = new LinearLayout(a);
        TextView chip = label(a, UiKit.KIND_NAME[0], 9, c[1], true);
        chip.setPadding(a.dp(8), a.dp(3), a.dp(8), a.dp(3));
        chip.setBackground(box(c[2], 0, 9, a));
        chipRow.addView(chip);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.topMargin = a.dp(8);
        card.addView(chipRow, cl);
        card.setLayoutParams(new LinearLayout.LayoutParams(-1, height));
        card.setMinimumHeight(height);
        return card;
    }

    /** Design A: two columns of cards, each card a miniature of its family. */
    static LinearLayout designA(MainActivity a, boolean night) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(14));
        root.setBackgroundColor(UiKit.skin().bg);
        root.addView(switchRow(a));
        // following the phone: one card, full width, above the families
        LinearLayout follow = new LinearLayout(a);
        follow.setGravity(Gravity.CENTER_VERTICAL);
        follow.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        boolean on = Selection.of(a).mode == Selection.FOLLOW;
        follow.setBackground(box(on ? UiKit.skin().accSoft : UiKit.skin().card, on ? UiKit.skin().acc : UiKit.skin().line, 14, a));
        follow.addView(label(a, UiKit.THEME_NAME[UiKit.FOLLOW_SYSTEM], UiKit.T_SMALL, on ? UiKit.skin().accInk : UiKit.skin().txt, on),
                new LinearLayout.LayoutParams(0, -2, 1));
        if (on) follow.addView(label(a, "\u2713", UiKit.T_SMALL, UiKit.skin().acc, true));
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, -2);
        fl.topMargin = a.dp(10);
        root.addView(follow, fl);
        LinearLayout cols = new LinearLayout(a);
        for (int col = 0; col < 2; col++) {
            LinearLayout column = new LinearLayout(a);
            column.setOrientation(LinearLayout.VERTICAL);
            for (int i = col; i < UiKit.FAMILIES.length; i += 2) {
                final int fam = i;
                LinearLayout cell = new LinearLayout(a);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.addView(mini(a, fam, night, a.dp(108)));
                cell.addView(label(a, UiKit.THEME_NAME[UiKit.FAMILIES[fam].day], 12, UiKit.skin().txt, false));
                cell.setOnClickListener(v -> a.pickTheme(night ? UiKit.FAMILIES[fam].night : UiKit.FAMILIES[fam].day));
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
                cl.topMargin = a.dp(10);
                if (col == 0) cl.setMarginEnd(a.dp(8)); else cl.setMarginStart(a.dp(8));
                column.addView(cell, cl);
            }
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(0, -2, 1);
            cols.addView(column, pl);
        }
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = a.dp(6);
        root.addView(cols, cl);
        return root;
    }

    /** Design B: one large preview of the family he is on, and a row of swatches to move between them. */
    static LinearLayout designB(MainActivity a, boolean night) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(14));
        root.setBackgroundColor(UiKit.skin().bg);
        root.addView(switchRow(a));
        final int fam = Selection.of(a).family;
        int[] c = colours(fam, night);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(a.dp(16), a.dp(16), a.dp(16), a.dp(16));
        page.setBackground(box(c[0], c[5], 18, a));
        TextView title = label(a, Reminder.leadWord(720), 20, c[3], true);
        page.addView(title);
        TextView sub = label(a, UiKit.KIND_NAME[0] + " · " + UiKit.KIND_NAME[1], 12, c[4], false);
        page.addView(sub);
        LinearLayout cardRow = new LinearLayout(a);
        cardRow.setGravity(Gravity.CENTER_VERTICAL);
        cardRow.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
        cardRow.setBackground(box(c[1], c[5], 14, a));
        View dot = new View(a);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(c[2]);
        dot.setBackground(dg);
        cardRow.addView(dot, new LinearLayout.LayoutParams(a.dp(12), a.dp(12)));
        TextView rowText = label(a, Reminder.leadWord(720), 13, c[3], true);
        rowText.setSingleLine(true);
        rowText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(0, -2, 1);
        rl.setMarginStart(a.dp(9));
        cardRow.addView(rowText, rl);
        TextView chip = label(a, UiKit.KIND_NAME[0], 11, c[1], true);
        chip.setPadding(a.dp(10), a.dp(4), a.dp(10), a.dp(4));
        chip.setBackground(box(c[2], 0, 10, a));
        cardRow.addView(chip);
        LinearLayout.LayoutParams crl = new LinearLayout.LayoutParams(-1, -2);
        crl.topMargin = a.dp(14);
        page.addView(cardRow, crl);
        root.addView(page);
        TextView name = label(a, UiKit.THEME_NAME[UiKit.FAMILIES[fam].day], 15, UiKit.skin().txt, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, a.dp(12), 0, a.dp(10));
        root.addView(name);
        // the swatches: one per family, the one he is on ringed
        LinearLayout sw = new LinearLayout(a);
        sw.setGravity(Gravity.CENTER);
        for (int i = 0; i < UiKit.FAMILIES.length; i++) {
            final int f = i;
            int[] fc = colours(f, night);
            View v = new View(a);
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(fc[2]);
            d.setStroke(a.dp(i == fam ? 3 : 1), i == fam ? UiKit.skin().txt : fc[5]);
            v.setBackground(d);
            v.setOnClickListener(x -> a.pickTheme(night ? UiKit.FAMILIES[f].night : UiKit.FAMILIES[f].day));
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(a.dp(26), a.dp(26));
            vl.setMarginStart(a.dp(5));
            vl.setMarginEnd(a.dp(5));
            sw.addView(v, vl);
        }
        root.addView(sw);
        LinearLayout follow = new LinearLayout(a);
        follow.setGravity(Gravity.CENTER);
        follow.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
        boolean on = Selection.of(a).mode == Selection.FOLLOW;
        follow.setBackground(box(on ? UiKit.skin().accSoft : UiKit.skin().card, on ? UiKit.skin().acc : UiKit.skin().line, 14, a));
        follow.addView(label(a, (on ? "\u2713\u2002" : "") + UiKit.THEME_NAME[UiKit.FOLLOW_SYSTEM], UiKit.T_SMALL,
                on ? UiKit.skin().accInk : UiKit.skin().txt, on));
        LinearLayout.LayoutParams fl2 = new LinearLayout.LayoutParams(-1, -2);
        fl2.topMargin = a.dp(12);
        root.addView(follow, fl2);
        return root;
    }

    /** Design C: the same single column, but every row carries a wide band of its family's colours. */
    static LinearLayout designC(MainActivity a, boolean night) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(14));
        root.setBackgroundColor(UiKit.skin().bg);
        root.addView(switchRow(a));
        root.addView(row(a, -1, night), new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < UiKit.FAMILIES.length; i++)
            root.addView(row(a, i, night), new LinearLayout.LayoutParams(-1, -2));
        return root;
    }

    static View row(MainActivity a, int fam, boolean night) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(a.dp(52));
        r.setPadding(a.dp(10), a.dp(6), a.dp(10), a.dp(6));
        boolean follow = fam < 0;
        boolean on = follow ? Selection.of(a).mode == Selection.FOLLOW : Selection.of(a).family == fam;
        if (on) r.setBackground(box(UiKit.skin().accSoft, 0, 12, a));
        String name = follow ? UiKit.THEME_NAME[UiKit.FOLLOW_SYSTEM] : UiKit.THEME_NAME[UiKit.FAMILIES[fam].day];
        TextView t = label(a, name, UiKit.T_SMALL, on ? UiKit.skin().accInk : UiKit.skin().txt, on);
        // setMaxLines, not setSingleLine: a horizontally-scrolling label draws no text in the render harness, which
        // is why this design's names came out as empty boxes
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        // the name takes its own width and a spacer takes the rest: a weighted label was measured to nothing here
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-2, -2);
        nl.setMarginEnd(a.dp(10));
        r.addView(t, nl);
        r.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
        if (!follow) {
            int[] c = colours(fam, night);
            LinearLayout band = new LinearLayout(a);
            band.setGravity(Gravity.CENTER_VERTICAL);
            band.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
            band.setBackground(box(c[0], c[5], 10, a));
            LinearLayout inner = new LinearLayout(a);
            inner.setGravity(Gravity.CENTER_VERTICAL);
            inner.setPadding(a.dp(6), a.dp(4), a.dp(6), a.dp(4));
            inner.setBackground(box(c[1], c[5], 7, a));
            View dot = new View(a);
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(c[2]);
            dot.setBackground(dg);
            inner.addView(dot, new LinearLayout.LayoutParams(a.dp(8), a.dp(8)));
            View bar = new View(a);
            GradientDrawable bgd = new GradientDrawable();
            bgd.setColor(c[4]);
            bgd.setCornerRadius(a.dp(2));
            bar.setBackground(bgd);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, a.dp(5), 1);
            sl.setMarginStart(a.dp(5));
            inner.addView(bar, sl);
            band.addView(inner, new LinearLayout.LayoutParams(0, -2, 1));
            TextView chip = label(a, UiKit.KIND_NAME[0], 8, c[1], true);
            chip.setPadding(a.dp(6), a.dp(2), a.dp(6), a.dp(2));
            chip.setBackground(box(c[2], 0, 7, a));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            cl.setMarginStart(a.dp(6));
            band.addView(chip, cl);
            band.setMinimumWidth(a.dp(150));
            // the band takes what is left after the name; a fixed width left the name squeezed to nothing
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1);
            r.addView(band, bl);
        }
        final int f = fam;
        r.setOnClickListener(v -> {
            if (f < 0) a.pickTheme(UiKit.FOLLOW_SYSTEM);
            else a.pickTheme(night ? UiKit.FAMILIES[f].night : UiKit.FAMILIES[f].day);
        });
        a.pressFx(r);
        return r;
    }

    /** The switch that is the only control changing the side, on every one of the three. */
    static View switchRow(MainActivity a) {
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0, 0, 0, a.dp(10));
        // a literal, not a string resource: this is a mock row for a design shot, and a screen that does not exist
        // must not be what keeps a string in the app
        wrap.addView(a.switchRow("Day and night", new boolean[]{!UiKit.LIGHT}, () -> { }));
        return wrap;
    }

    private void shot(String name, LinearLayout page) throws Exception {
        page.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST));
        page.layout(0, 0, page.getMeasuredWidth(), page.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, page.getMeasuredWidth()), Math.max(1, page.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(UiKit.skin().bg);
        page.draw(c);
        FileOutputStream o = new FileOutputStream(new File(DlgShotsTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    static MainActivity app(String lang) {
        MainActivity a = ShotTest.open(lang, UiKit.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void threeDesignsInArabic() throws Exception {
        shot("picker-a-cards-ar", designA(app("ar"), false));
        shot("picker-b-preview-ar", designB(app("ar"), false));
        shot("picker-c-bands-ar", designC(app("ar"), false));
    }

    @Test public void threeDesignsInEnglish() throws Exception {
        shot("picker-a-cards-en", designA(app("en"), false));
        shot("picker-b-preview-en", designB(app("en"), false));
        shot("picker-c-bands-en", designC(app("en"), false));
    }
}
