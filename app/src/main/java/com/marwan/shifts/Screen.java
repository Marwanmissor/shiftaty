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

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    final MainActivity a;
    Screen(MainActivity a) { this.a = a; }
    /** Add this screen's views to the column. */
    abstract void build(LinearLayout root);

    int dp(int v) { return Glass.dp(v); }

    /**
     * No hospital at all. A fresh install starts here now, so the block says what is missing in one line and carries
     * the one control that fixes it, the same button on Day, on Calendar and in Settings. It is never an empty card
     * that leaves him looking for a way in.
     */
    View noHospitalBlock() {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(2), dp(2), dp(2), dp(2));
        TextView t = a.tv(Loc.s(R.string.no_hosp_title), UiKit.T_TITLE, sk().txt, true);
        t.setTypeface(Fonts.title());
        c.addView(t);
        TextView sub = a.tv(Loc.s(R.string.no_hosp_sub), UiKit.T_MICRO, sk().muted, false);
        sub.setPadding(0, dp(4), 0, dp(12));
        Loc.direction(sub);
        c.addView(sub);
        c.addView(a.addHospitalButton(), new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        return p;
    }

    /**
     * The header he approved (اتجاه أ): the small line on the start side, the big date beside it, then the theme
     * toggle and the screen's own round buttons, all centred on the same baseline. The date used to sit alone at
     * 24sp under a 12sp greeting, which read as two unrelated rows. There used to be a third slot on the far end
     * for a Hijri date; the header stopped showing one, so the slot and the calendar code behind it are gone.
     */
    View header(String small, String title, View... actions) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(4), dp(2), dp(4));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout line = new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView s = a.tv(small, 12, sk().muted, false);
        s.setMaxLines(1);
        TextView t = a.tv(title, a.narrow() ? 16 : 17, sk().txt, true);
        t.setTypeface(Fonts.title());
        t.setMaxLines(1);
        t.setPadding(dp(7), 0, dp(7), 0);
        if (android.os.Build.VERSION.SDK_INT >= 26)
            t.setAutoSizeTextTypeUniformWithConfiguration(13, a.narrow() ? 16 : 17, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        // the small line goes above the title, not beside it: on one line the two ran into each other and into the
        // icons on the right («كل حاجة تحت إيدك» over «الأدوات» and the moon, his recording of 24 December)
        if (small != null && small.length() > 0) {
            s.setPadding(dp(7), 0, dp(7), 0);
            col.addView(s);
            col.addView(t);
        } else {
            line.addView(t);
            col.addView(line);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout ctl = new LinearLayout(a);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        ctl.addView(a.themeToggle(), new LinearLayout.LayoutParams(dp(34), dp(34)));
        for (View v : actions) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(34), dp(34));
            p.setMargins(dp(5), 0, 0, 0);
            ctl.addView(v, p);
        }
        // the header's own buttons keep their 34dp picture and answer a 48dp finger: the room comes from the row's
        // padding and the gap between them, never from the glyph, so no approved screen changes by a pixel
        Hit.fatFinger(a, ctl, 48);
        row.addView(ctl);
        a.drift = row;          // the one view the column's scroll drifts and fades
        return row;
    }

    /** A glass button with a drawn line icon, so no screen has to lean on a text glyph. */
    View iconBtnGlyph(int glyph, String desc, View.OnClickListener c) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        // a 20dp corner on a 32dp button is a circle, and a circle is a capsule with the radius at half the height:
        // in the squircle language the button takes the same corner as every other control
        box.setBackground(Glass.surface(Ctrl.on() ? Ctrl.radius() : 20, sk().cyan, 0.5f));
        box.addView(new Glyphs.Icon(a, glyph, sk().txt),
                new android.widget.FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        box.setContentDescription(desc);
        box.setOnClickListener(c);
        a.pressFx(box);
        return box;
    }

    /** Round glass button holding one glyph. */
    /**
     * The same chip as iconBtn(String...), holding a glyph drawn here instead of one taken from the font. The clear
     * button was an emoji, which came out as a shaded object between three line glyphs; this draws the same can at
     * their stroke weight and their optical size.
     */
    View iconChip(View inner, String desc, View.OnClickListener c) {
        android.widget.FrameLayout f = new android.widget.FrameLayout(a);
        f.setBackground(Glass.surface(Ctrl.on() ? Ctrl.radius() : 23, sk().cyan, 0.5f));
        f.setContentDescription(desc);
        f.setOnClickListener(c);
        a.pressFx(f);
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(dp(20), dp(20));
        lp.gravity = Gravity.CENTER;
        f.addView(inner, lp);
        return f;
    }

    /** A trash can in strokes: lid, handle, two walls, a floor and one rib, at the weight of the glyphs beside it. */
    View trashGlyph() {
        return new View(a) {
            final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(android.graphics.Canvas cv) {
                float w = getWidth(), h = getHeight(), cx = w / 2f;
                float top = h * 0.34f, bot = h * 0.80f, half = w * 0.20f;
                p.setColor(sk().txt);
                p.setStyle(android.graphics.Paint.Style.STROKE);
                p.setStrokeWidth(dp(2));
                p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
                cv.drawLine(cx - half * 1.30f, top, cx + half * 1.30f, top, p);
                cv.drawLine(cx - half * 0.50f, top - h * 0.08f, cx + half * 0.50f, top - h * 0.08f, p);
                cv.drawLine(cx - half, top + h * 0.07f, cx - half * 0.86f, bot, p);
                cv.drawLine(cx + half, top + h * 0.07f, cx + half * 0.86f, bot, p);
                cv.drawLine(cx - half * 0.86f, bot, cx + half * 0.86f, bot, p);
                cv.drawLine(cx, top + h * 0.16f, cx, bot - h * 0.10f, p);
            }
        };
    }

    TextView iconBtn(String glyph, String desc, View.OnClickListener c) {
        TextView v = a.tv(glyph, 20, sk().txt, false);
        v.setGravity(Gravity.CENTER);
        v.setBackground(Glass.surface(sk().m.radius, sk().cyan, 0.5f));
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
        top.setBackgroundColor(sk().line);
        band.addView(top, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        TextView b = a.tv(Loc.s(R.string.basmala), a.narrow() ? 26 : 31, sk().txt, false);
        b.setTypeface(Fonts.basmala());
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setPadding(0, dp(a.narrow() ? 8 : 10), 0, dp(a.narrow() ? 10 : 12));
        band.addView(b, new LinearLayout.LayoutParams(-1, -2));
        View bot = new View(a);
        bot.setBackgroundColor(sk().line);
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

    /** ‹ range › capsule that moves between periods. */
    View periodNav(Calendar ps, Calendar pe) {
        LinearLayout nav = new LinearLayout(a);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setBackground(Glass.surface(Ctrl.CORNER, sk().cyan, 0.45f));
        nav.setPadding(dp(4), 0, dp(4), 0);
        TextView pv = a.tv("‹", 30, sk().cyan, true), nx = a.tv("›", 30, sk().cyan, true);
        for (TextView x : new TextView[]{pv, nx}) { x.setGravity(Gravity.CENTER); x.setMinimumHeight(dp(52)); x.setMinimumWidth(dp(52)); a.pressFx(x); }
        pv.setContentDescription(Loc.s(R.string.s253)); nx.setContentDescription(Loc.s(R.string.s254));
        pv.setOnClickListener(v -> { a.animNext = true; a.periodOffset--; a.render(); });
        nx.setOnClickListener(v -> { a.animNext = true; a.periodOffset++; a.render(); });
        String range = MainActivity.ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ps.get(Calendar.MONTH)] + MainActivity.arrow() + MainActivity.ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[pe.get(Calendar.MONTH)] + " " + MainActivity.ar(pe.get(Calendar.YEAR));
        TextView rg = a.tv(range, 16, sk().txt, true);
        rg.setGravity(Gravity.CENTER);
        rg.setOnClickListener(v -> { a.animNext = true; a.periodOffset = a.reqMode ? 1 : 0; a.render(); });
        nav.addView(pv);
        nav.addView(rg, new LinearLayout.LayoutParams(0, -2, 1));
        nav.addView(nx);
        return nav;
    }

    /** Wraps a background with a coloured ring (selected / today). */
    Drawable ringed(Drawable bg, int color, int radiusDp, int widthDp) {
        // the ring takes the capped shape, so on a square cell it is the same circle the fill draws instead of a
        // rounded square sitting on a circle (his 4x look at the frame, 27 December)
        GradientDrawable ring = new Glass.Capped(0.3f);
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
