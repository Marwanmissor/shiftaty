package com.marwan.shifts;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;

/** One tab of the app. A screen fills the scrolling column; MainActivity owns navigation, data and dialogs. */
abstract class Screen {
    final MainActivity a;
    Screen(MainActivity a) { this.a = a; }
    /** Add this screen's views to the column. */
    abstract void build(LinearLayout root);

    int dp(int v) { return Glass.dp(v); }

    LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        return p;
    }

    /**
     * The header he approved (اتجاه أ): the small line on the start side, the big date under it, the theme toggle and
     * the screen's own round buttons, and an optional second date on the far end (the Hijri one on اليوم).
     */
    View header(String small, String title, View... actions) {
        return headerRow(small, title, null, actions);
    }

    /**
     * The screen header on one line: greeting, date and Hijri date at one size scale, then the controls,
     * all centred on the same baseline. The date used to sit alone at 24sp under a 12sp greeting, which read
     * as two unrelated rows.
     */
    View headerRow(String small, String title, String end, View... actions) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(4), dp(2), dp(4));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout line = new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView s = a.tv(small, 12, MainActivity.MUTED, false);
        s.setMaxLines(1);
        TextView t = a.tv(title, a.narrow() ? 16 : 17, MainActivity.TXT, true);
        t.setTypeface(Fonts.title());
        t.setMaxLines(1);
        t.setPadding(dp(7), 0, dp(7), 0);
        if (android.os.Build.VERSION.SDK_INT >= 26)
            t.setAutoSizeTextTypeUniformWithConfiguration(13, a.narrow() ? 16 : 17, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        line.addView(s);
        line.addView(t);
        if (end != null && end.length() > 0) {
            TextView e = a.tv(end, 12, MainActivity.MUTED, false);
            e.setMaxLines(1);
            line.addView(e);
        }
        col.addView(line);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout ctl = new LinearLayout(a);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        ctl.addView(a.themeToggle(), new LinearLayout.LayoutParams(dp(34), dp(34)));
        for (View v : actions) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(34), dp(34));
            p.setMargins(dp(5), 0, 0, 0);
            ctl.addView(v, p);
        }
        row.addView(ctl);
        return row;
    }

    /** A round glass button with a drawn line icon, so no screen has to lean on a text glyph. */
    View iconBtnGlyph(int glyph, String desc, View.OnClickListener c) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        box.setBackground(Glass.surface(20, MainActivity.CYAN, 0.5f));
        box.addView(new Glyphs.Icon(a, glyph, MainActivity.TXT),
                new android.widget.FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        box.setContentDescription(desc);
        box.setOnClickListener(c);
        a.pressFx(box);
        return box;
    }

    /** Round glass button holding one glyph. */
    TextView iconBtn(String glyph, String desc, View.OnClickListener c) {
        TextView v = a.tv(glyph, 20, MainActivity.TXT, false);
        v.setGravity(Gravity.CENTER);
        v.setBackground(Glass.surface(23, MainActivity.CYAN, 0.5f));
        v.setContentDescription(desc);
        v.setOnClickListener(c);
        a.pressFx(v);
        return v;
    }

    /**
     * The basmala band: Scheherazade New with its full tashkeel, between two hairlines that run the full width of the
     * screen (the column is padded, so the band bleeds back out to the glass).
     */
    View basmala(LinearLayout root) {
        LinearLayout band = new LinearLayout(a);
        band.setOrientation(LinearLayout.VERTICAL);
        View top = new View(a);
        top.setBackgroundColor(MainActivity.LINE);
        band.addView(top, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        TextView b = a.tv(Loc.s(R.string.basmala), a.narrow() ? 26 : 31, MainActivity.TXT, false);
        b.setTypeface(Fonts.basmala());
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setPadding(0, dp(a.narrow() ? 8 : 10), 0, dp(a.narrow() ? 10 : 12));
        band.addView(b, new LinearLayout.LayoutParams(-1, -2));
        View bot = new View(a);
        bot.setBackgroundColor(MainActivity.LINE);
        band.addView(bot, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(2);
        lp.setMarginStart(-root.getPaddingLeft());
        lp.setMarginEnd(-root.getPaddingRight());
        band.setLayoutParams(lp);
        return band;
    }

    /** A moment written the way the app writes times: today's hours and minutes, otherwise the day and the time. */
    String whenMs(long ms) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ms);
        java.util.Calendar td = java.util.Calendar.getInstance();
        String hm = String.format(java.util.Locale.US, "%02d:%02d", c.get(java.util.Calendar.HOUR_OF_DAY),
                c.get(java.util.Calendar.MINUTE));
        if (!Loc.en) hm = Extras.arDigits(hm);
        if (c.get(java.util.Calendar.YEAR) == td.get(java.util.Calendar.YEAR)
                && c.get(java.util.Calendar.DAY_OF_YEAR) == td.get(java.util.Calendar.DAY_OF_YEAR))
            return Loc.f(R.string.upd_today, hm);
        return Extras.arDigits(c.get(java.util.Calendar.DAY_OF_MONTH) + "/" + (c.get(java.util.Calendar.MONTH) + 1)) + " " + hm;
    }

    TextView sectionLabel(String t) {
        // on the sheet themes a section is a small spaced upper-case label, the same one the stats sections use
        TextView v = UiKit.M.flat ? a.label(t) : a.tv(t, 13, MainActivity.MUTED, true);
        v.setPadding(dp(6), dp(18), dp(6), dp(2));
        return v;
    }

    /** ‹ range › capsule that moves between periods. */
    View periodNav(Calendar ps, Calendar pe) {
        LinearLayout nav = new LinearLayout(a);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setBackground(Glass.surface(UiKit.rr(26), MainActivity.CYAN, 0.45f));
        nav.setPadding(dp(4), 0, dp(4), 0);
        TextView pv = a.tv("‹", 30, MainActivity.CYAN, true), nx = a.tv("›", 30, MainActivity.CYAN, true);
        for (TextView x : new TextView[]{pv, nx}) { x.setGravity(Gravity.CENTER); x.setMinimumHeight(dp(52)); x.setMinimumWidth(dp(52)); a.pressFx(x); }
        pv.setContentDescription(Loc.s(R.string.s253)); nx.setContentDescription(Loc.s(R.string.s254));
        pv.setOnClickListener(v -> { a.animNext = true; a.periodOffset--; a.render(); });
        nx.setOnClickListener(v -> { a.animNext = true; a.periodOffset++; a.render(); });
        String range = MainActivity.ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ps.get(Calendar.MONTH)] + MainActivity.arrow() + MainActivity.ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[pe.get(Calendar.MONTH)] + " " + MainActivity.ar(pe.get(Calendar.YEAR));
        TextView rg = a.tv(range, 16, MainActivity.TXT, true);
        rg.setGravity(Gravity.CENTER);
        rg.setOnClickListener(v -> { a.animNext = true; a.periodOffset = a.reqMode ? 1 : 0; a.render(); });
        nav.addView(pv);
        nav.addView(rg, new LinearLayout.LayoutParams(0, -2, 1));
        nav.addView(nx);
        return nav;
    }

    /** Wraps a background with a coloured ring (selected / today). */
    Drawable ringed(Drawable bg, int color, int radiusDp, int widthDp) {
        GradientDrawable ring = new GradientDrawable();
        ring.setColor(Color.TRANSPARENT);
        ring.setCornerRadius(dp(radiusDp));
        ring.setStroke(dp(widthDp), color);
        return new LayerDrawable(new Drawable[]{bg, ring});
    }

    /** Shift as a coloured glass badge. */
    TextView badge(int[] s, boolean showHosp) {
        boolean off = MainActivity.off(s[0]);
        String t = MainActivity.KIND_NAME[s[0]] + (showHosp && !off ? "  ·  " + a.hospName(s[1]) : "");
        TextView b = a.tv(t, 15, a.inkOf(s), true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(7), dp(14), dp(7));
        b.setBackground(Glass.accent(14, a.fillOf(s)));
        return b;
    }
}
