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

    /** Big screen title with a small line above it and round glass buttons on the far side. */
    View header(String small, String title, View... actions) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(4), dp(4), dp(2));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(a.tv(small, 13, MainActivity.MUTED, false));
        TextView t = a.tv(title, 30, MainActivity.TXT, true);
        t.setPadding(0, dp(2), 0, 0);
        col.addView(t);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(a.themeToggle(), new LinearLayout.LayoutParams(dp(40), dp(40)));
        for (View v : actions) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(46), dp(46));
            p.setMargins(dp(4), 0, dp(4), 0);
            row.addView(v, p);
        }
        return row;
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

    TextView sectionLabel(String t) {
        TextView v = a.tv(t, 13, MainActivity.MUTED, true);
        v.setPadding(dp(6), dp(18), dp(6), dp(2));
        return v;
    }

    /** ‹ range › capsule that moves between periods. */
    View periodNav(Calendar ps, Calendar pe) {
        LinearLayout nav = new LinearLayout(a);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setBackground(Glass.surface(26, MainActivity.CYAN, 0.45f));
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
