package com.marwan.shifts;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * الإعدادات as a board of cards (اتجاه «لوحة»), not a list of rows: every card shows its own current value without
 * opening anything, and the four cards with details open a full page of their own. Only the hospitals card edits in
 * place. Everything saves the moment it changes, and the side effects the old Save button used to run (shift times,
 * reminders, the period, the theme, the language) run with it.
 *
 * Sizes come from the approved 1080px reference divided by 2.63 (1dp), the wide layout starts at 361dp and a tablet
 * caps the content at 840dp, exactly as the spec sheet describes.
 */
class SettingsScreen {
    static final int PAGE_BOARD = 0, PAGE_ROSTER = 1, PAGE_ALERTS = 2, PAGE_LOOK = 3, PAGE_BACKUP = 4;

    final MainActivity a;
    int page = PAGE_BOARD;
    /** Which hospital the shared colour palette under the rows belongs to. */
    int sel = -1;

    SettingsScreen(MainActivity a) { this.a = a; }

    int dp(int v) { return Glass.dp(v); }
    float s() { return a.tablet() ? 1.1f : 1f; }
    int sp(float v) { return Math.max(8, Math.round(v * s())); }

    // ---------- shared pieces ----------
    LinearLayout.LayoutParams fullLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(8);
        return p;
    }

    Drawable cardBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.CARD);
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), UiKit.LINE);
        return g;
    }

    LinearLayout card() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(cardBg());
        l.setPadding(dp(12), dp(12), dp(12), dp(12));
        return l;
    }

    /** One column of the shift-time table: both boxes are the same width on every row. */
    LinearLayout.LayoutParams colLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(54), -2);
        p.setMarginEnd(dp(5));
        return p;
    }

    /** The word over a shift-time column, so a box is never unlabelled. */
    TextView colHead(String t) {
        TextView v = txt(t, UiKit.T_MICRO, UiKit.MUTED, false);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    TextView txt(String t, float size, int color, boolean bold) {
        return a.tv(t, sp(size), color, bold);
    }

    /** Card head: tinted icon square, the card title, and an optional value at the far end. */
    LinearLayout head(int glyph, String title, String end, int endColor) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.ACC_SOFT);
        g.setCornerRadius(dp(8));
        box.setBackground(g);
        box.addView(new Glyphs.Icon(a, glyph, UiKit.ACC), new android.widget.FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER));
        row.addView(box, new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
        tl.setMarginStart(dp(8));
        row.addView(txt(title, UiKit.T_BODY, UiKit.TXT, true), tl);
        if (end != null && end.length() > 0) row.addView(txt(end, 10.5f, endColor, false));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
        rl.topMargin = dp(10);
        row.setLayoutParams(rl);
        return row;
    }

    /** A stored millisecond stamp as he reads a time: «النهاردة ٠٨:١٠», or the day and the time. */
    String when(long ms) {
        if (ms <= 0) return Loc.s(R.string.upd_never);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        Calendar td = Calendar.getInstance();
        String hm = String.format(java.util.Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
        if (!Loc.en) hm = Extras.arDigits(hm);
        if (c.get(Calendar.YEAR) == td.get(Calendar.YEAR) && c.get(Calendar.DAY_OF_YEAR) == td.get(Calendar.DAY_OF_YEAR))
            return Loc.f(R.string.upd_today, hm);
        return MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)] + " · " + hm;
    }

    /**
     * التحديثات: the version running, what the last check found, and the one button that acts on it. Nothing here
     * talks to the network on the main thread, and nothing installs anything without him tapping.
     */
    LinearLayout updateCard() {
        LinearLayout c = card();
        final boolean err = a.sp.getBoolean(Sync.A_ERR, false);
        final boolean found = a.sp.getBoolean(Sync.A_FOUND, false);
        final long at = a.sp.getLong(Sync.A_AT, 0);
        final String tag = a.sp.getString(Sync.A_TAG, "");
        final String body = a.sp.getString(Sync.A_BODY, "");
        final long size = a.sp.getLong(Sync.A_SIZE, 0);
        c.addView(head(Glyphs.CYCLE, Loc.s(R.string.upd_title), a.updChecking ? Loc.s(R.string.upd_checking) : a.ver(), UiKit.MUTED));
        String state;
        int col;
        if (found && tag.length() > 0) { state = Loc.f(R.string.upd_available, Version.plain(tag)); col = MainActivity.GREEN; }
        else if (err) { state = Loc.s(R.string.upd_offline); col = MainActivity.AMBER; }
        else if (at > 0) { state = Loc.s(R.string.upd_latest); col = MainActivity.GREEN; }
        else { state = Loc.s(R.string.upd_checking); col = UiKit.MUTED; }
        TextView st = txt(state, UiKit.T_SMALL, col, true);
        st.setPadding(dp(2), dp(7), dp(2), 0);
        c.addView(st);
        if (err && at > 0) {
            TextView h = txt(Loc.s(R.string.upd_offline_hint), 10.5f, UiKit.MUTED, false);
            h.setPadding(dp(2), dp(2), dp(2), 0);
            c.addView(h);
        }
        if (found && body.length() > 0) {
            TextView w = txt(Loc.s(R.string.upd_whatsnew), 10.5f, UiKit.MUTED, true);
            w.setPadding(dp(2), dp(9), dp(2), 0);
            c.addView(w);
            TextView bd = txt(body, UiKit.T_SMALL, UiKit.TXT, false);
            bd.setPadding(dp(2), dp(2), dp(2), 0);
            c.addView(bd);
        }
        if (found && size > 0) {
            TextView sz = txt(Loc.f(R.string.upd_mb, a.numLoc(Math.round(size / 10485.76) / 100.0)), 10.5f, UiKit.MUTED, false);
            sz.setPadding(dp(2), dp(4), dp(2), 0);
            c.addView(sz);
        }
        LinearLayout br = new LinearLayout(a);
        br.setPadding(0, dp(10), 0, 0);
        TextView go = a.pill(a.updChecking ? Loc.s(R.string.upd_checking) : Loc.s(found ? R.string.upd_download : R.string.upd_check),
                found ? MainActivity.GREEN : MainActivity.CYAN, true);
        go.setMinimumHeight(dp(38));
        go.setOnClickListener(v -> {
            if (a.updChecking) return;
            if (found) a.installUpdate(); else a.checkUpdates();
        });
        br.addView(go, a.weight());
        c.addView(br);
        TextView lc = txt(Loc.f(R.string.upd_last_check, when(at)), 10.5f, UiKit.MUTED, false);
        lc.setPadding(dp(2), dp(7), dp(2), 0);
        c.addView(lc);
        return c;
    }

    View divider() {
        View v = new View(a);
        v.setBackgroundColor(UiKit.LINE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        p.topMargin = dp(8);
        p.bottomMargin = dp(4);
        v.setLayoutParams(p);
        return v;
    }

    LinearLayout kv(String k, String v) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(20));
        r.addView(txt(k, UiKit.T_SMALL, UiKit.MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(txt(v, 12.5f, UiKit.INK2, false));
        return r;
    }

    LinearLayout bigValue(String big, String unit, String under) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.BOTTOM);
        row.addView(txt(big, a.narrow() ? 28 : 33, UiKit.TXT, true));
        if (unit != null) {
            TextView u = txt(unit, 11.5f, UiKit.MUTED, false);
            u.setPadding(dp(5), 0, 0, dp(2));
            row.addView(u);
        }
        col.addView(row);
        if (under != null) {
            TextView un = txt(under, UiKit.T_SMALL, UiKit.INK2, false);
            un.setPadding(0, dp(4), 0, 0);
            col.addView(un);
        }
        return col;
    }

    TextView button(String label, boolean primary, final Runnable run) {
        TextView b = txt(label, 11.5f, primary ? UiKit.ON_ACC : UiKit.INK2, true);
        b.setGravity(Gravity.CENTER);
        b.setMaxLines(1);
        b.setMinHeight(dp(33));
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        if (primary) {
            GradientDrawable g = new GradientDrawable();
            g.setColor(UiKit.ACC);
            g.setCornerRadius(dp(11));
            b.setBackground(g);
        } else {
            GradientDrawable g = new GradientDrawable();
            g.setColor(Color.TRANSPARENT);
            g.setCornerRadius(dp(11));
            g.setStroke(dp(1), UiKit.LINE);
            b.setBackground(g);
        }
        if (run != null) { b.setOnClickListener(v -> run.run()); a.pressFx(b); }
        return b;
    }

    void topBar(LinearLayout root, String title) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        String t = title == null ? Loc.s(R.string.sb_title) : title;
        col.addView(txt(t, UiKit.T_DISPLAY, UiKit.TXT, true));
        if (title == null) col.addView(txt(Loc.f(R.string.sb_sub, Loc.arabicDigits(a.ver()), a.langLabel()), UiKit.T_MICRO, UiKit.MUTED, false));
        if (title == null) col.addView(txt(Loc.f(R.string.sb_build, BuildConfig.GIT_HASH, BuildConfig.BUILD_DATE), UiKit.T_MICRO, UiKit.MUTED, false));
        row.addView(backButton(), new LinearLayout.LayoutParams(dp(32), dp(32)));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1);
        cl.setMarginStart(dp(10));
        row.addView(col, cl);
        root.addView(row);
    }

    View backButton() {
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.TRANSPARENT);
        g.setCornerRadius(dp(11));
        g.setStroke(dp(1), UiKit.LINE);
        box.setBackground(g);
        Glyphs.Icon ic = new Glyphs.Icon(a, Glyphs.BACK, UiKit.INK2);
        box.addView(ic, new android.widget.FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
        box.setContentDescription(Loc.s(R.string.sb_back));
        box.setOnClickListener(v -> a.settingsBack());
        a.pressFx(box);
        return box;
    }

    // ---------- the board ----------
    void build(LinearLayout root) {
        List<Integer> ids = a.hids();
        if (sel < 0 || !ids.contains(sel)) sel = ids.isEmpty() ? -1 : ids.get(0);
        if (page == PAGE_BOARD) { board(root); return; }
        topBar(root, pageTitle());
        switch (page) {
            case PAGE_ROSTER: rosterPage(root); break;
            case PAGE_ALERTS: alertsPage(root); break;
            case PAGE_LOOK: lookPage(root); break;
            default: backupPage(root); break;
        }
    }

    String pageTitle() {
        switch (page) {
            case PAGE_ROSTER: return Loc.s(R.string.sb_roster);
            case PAGE_ALERTS: return Loc.s(R.string.sb_alerts);
            case PAGE_LOOK: return Loc.s(R.string.sb_look);
            default: return Loc.s(R.string.sb_backup);
        }
    }

    void board(LinearLayout root) {
        topBar(root, null);
        // the sheet's list: one card, five rows, a hairline between them, the control at the far end
        LinearLayout c = card();
        c.setPadding(dp(14), dp(3), dp(14), dp(3));
        final List<Integer> ids = a.hids();

        String mode = UiKit.THEME_NAME[UiKit.concrete(a, UiKit.stored(a.sp))];
        c.addView(sheetRow(Loc.s(R.string.st_row_look), a.langLabel() + " \u00b7 " + mode,
                chip("\u0639\u0631\u0628\u064a / EN", () -> {
                    a.switchLang(Loc.en ? "ar" : "en");
                    a.animNext = false;
                    a.render();
                }),
                () -> openPage(PAGE_LOOK)));

        c.addView(rowLine());

        StringBuilder hs = new StringBuilder();
        // every hospital, and the target in the unit that hospital is counted in: the row used to stop at the
        // second hospital and print the target in hours with nothing saying what the figure was
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) hs.append(" \u00b7 ");
            int h = ids.get(i);
            TargetCount t = a.target(h);
            hs.append(a.hospName(h));
            if (t.isSet()) hs.append(" (").append(DataLayer.shiftsCount(t.value())).append(")");
        }
        if (ids.isEmpty()) hs.append(Loc.s(R.string.sb_no_hosp));
        c.addView(sheetRow(Loc.s(R.string.st_row_hosp), hs.toString(), dotsFor(ids),
                () -> openPage(PAGE_ROSTER)));

        c.addView(rowLine());

        final boolean[] shifts = {a.sp.getBoolean("remind1h", true)};
        c.addView(sheetRow(Loc.s(R.string.st_row_shifts),
                shifts[0] ? Loc.s(R.string.sb_hour_before) : Loc.s(R.string.sb_off),
                toggle(shifts[0], on -> {
                    shifts[0] = on;
                    a.sp.edit().putBoolean("remind1h", on).apply();
                    a.rescheduleReminders();
                    a.animNext = false;
                    a.render();
                }),
                () -> openPage(PAGE_ALERTS)));

        c.addView(rowLine());

        final boolean[] pray = {a.sp.getBoolean("prayOn", true)};
        String city = a.sp.getString(PrayerCache.K_CITY, "");
        c.addView(sheetRow(Loc.s(R.string.st_row_prayer) + (city.length() > 0 ? " \u00b7 " + city : ""),
                pray[0] ? Loc.s(R.string.st_at_adhan) : Loc.s(R.string.sb_off),
                toggle(pray[0], on -> {
                    pray[0] = on;
                    a.sp.edit().putBoolean("prayOn", on).apply();
                    a.rescheduleReminders();
                    a.animNext = false;
                    a.render();
                }),
                () -> openPage(PAGE_ALERTS)));

        c.addView(rowLine());

        c.addView(sheetRow(Loc.s(R.string.st_row_backup), Loc.s(R.string.st_backup_sub), chevron(),
                () -> openPage(PAGE_BACKUP)));

        root.addView(c, fullLp());
        root.addView(updateCard(), fullLp());
    }

    /** One row of the sheet's list: title and its current value on the reading edge, the control at the far end. */
    LinearLayout sheetRow(String title, String sub, View control, Runnable tap) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(14), dp(2), dp(14));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(txt(title, UiKit.T_BODY, UiKit.TXT, true));
        if (sub != null && sub.length() > 0) {
            TextView v = txt(sub, UiKit.T_MICRO, UiKit.MUTED, false);
            v.setPadding(0, dp(3), 0, 0);
            col.addView(v);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        if (control != null) {
            // a control that knows its own size keeps it; the rest are measured to their content
            LinearLayout.LayoutParams cl = control.getLayoutParams() instanceof LinearLayout.LayoutParams
                    ? (LinearLayout.LayoutParams) control.getLayoutParams()
                    : new LinearLayout.LayoutParams(-2, -2);
            cl.setMarginStart(dp(10));
            row.addView(control, cl);
        }
        if (tap != null) {
            row.setOnClickListener(v -> tap.run());
            a.pressFx(row);
        }
        return row;
    }

    /** The hairline between two rows of the list. */
    View rowLine() {
        View v = new View(a);
        v.setBackgroundColor(UiKit.LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
        return v;
    }

    /** The current value as a chip, and a tap that changes it. */
    View chip(String t, Runnable tap) {
        TextView v = txt(t, UiKit.T_MICRO, UiKit.ACC_INK, true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.ACC_SOFT);
        g.setCornerRadius(dp(9));
        v.setBackground(g);
        v.setPadding(dp(9), dp(5), dp(9), dp(5));
        if (tap != null) { v.setOnClickListener(x -> tap.run()); a.pressFx(v); }
        return v;
    }

    /** The chevron that says this row opens a page. */
    View chevron() {
        // the glyph the bidi pass would mirror, so it is pinned: it points out of the row in either language
        TextView v = txt(Loc.rtl ? "\u2039" : "\u203a", UiKit.T_TITLE, UiKit.MUTED, false);
        v.setTextDirection(View.TEXT_DIRECTION_LTR);
        v.setPadding(dp(6), 0, dp(2), 0);
        return v;
    }

    /** One dot per hospital in its own colour, the way the sheet sums the row up at a glance. */
    View dotsFor(List<Integer> ids) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // the dots read in the same order as the names in the line above them, in either language
        row.setLayoutDirection(Loc.rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        for (int i = 0; i < ids.size() && i < 4; i++) {
            View d = new View(a);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(a.hospColorRaw(ids.get(i)));
            d.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(9), dp(9));
            lp.setMarginStart(i == 0 ? 0 : dp(4));
            row.addView(d, lp);
        }
        return row;
    }

    /**
     * The sheet's switch, drawn rather than themed: a 40x22 pill with a white thumb that sits at the far end when it
     * is on, at the reading edge when it is off. The platform widget measures badly in the render and mirrors itself.
     */
    View toggle(boolean on, BoolCb set) {
        final boolean[] state = {on};
        final android.widget.FrameLayout pill = new android.widget.FrameLayout(a);
        final View track = new View(a);
        final View thumb = new View(a);
        GradientDrawable th = new GradientDrawable();
        th.setShape(GradientDrawable.OVAL);
        th.setColor(0xFFFFFFFF);
        thumb.setBackground(th);
        pill.addView(track, new android.widget.FrameLayout.LayoutParams(-1, -1));
        pill.addView(thumb, new android.widget.FrameLayout.LayoutParams(dp(16), dp(16)));
        final Runnable paint = () -> {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(11));
            // the track is a fill: it carries the value its white thumb needs, not the lifted text accent
            g.setColor(state[0] ? UiKit.solid(UiKit.ACC) : UiKit.LINE);
            track.setBackground(g);
            android.widget.FrameLayout.LayoutParams tp = (android.widget.FrameLayout.LayoutParams) thumb.getLayoutParams();
            boolean thumbAtEnd = state[0] != Loc.rtl;   // on: the far end of the pill, whichever way it reads
            tp.gravity = (thumbAtEnd ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL;
            tp.setMarginStart(dp(3)); tp.setMarginEnd(dp(3));
            thumb.setLayoutParams(tp);
        };
        paint.run();
        pill.setOnClickListener(v -> { state[0] = !state[0]; paint.run(); set.call(state[0]); });
        a.pressFx(pill);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(22));
        pill.setLayoutParams(lp);
        return pill;
    }

    View footer() {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(6), dp(16), dp(6), dp(10));
        TextView one = txt(Loc.s(R.string.sb_footer1), 9.5f, UiKit.MUTED, false);
        TextView two = txt(Loc.f(R.string.sb_footer2, a.ver()), 9.5f, UiKit.MUTED, false);
        one.setGravity(Gravity.CENTER); two.setGravity(Gravity.CENTER);
        col.addView(one);
        col.addView(two);
        return col;
    }

    // ---------- hospitals ----------
    LinearLayout hospCard() {
        LinearLayout c = card();
        LinearLayout h = new LinearLayout(a);
        h.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.ACC_SOFT);
        g.setCornerRadius(dp(8));
        box.setBackground(g);
        box.addView(new Glyphs.Icon(a, Glyphs.BUILDING, UiKit.ACC), new android.widget.FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER));
        h.addView(box, new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
        tl.setMarginStart(dp(8));
        h.addView(txt(Loc.s(R.string.sb_hospitals), UiKit.T_BODY, UiKit.TXT, true), tl);
        TextView add = txt("+ " + Loc.s(R.string.sb_add), UiKit.T_MICRO, UiKit.ACC, true);
        add.setPadding(dp(8), dp(6), dp(2), dp(6));
        add.setOnClickListener(v -> addHospital());
        h.addView(add);
        c.addView(h);
        // with two rosters or more, the card says which one is in front of him
        if (a.rosters().size() >= 2) c.addView(txt(a.rosterName(a.activeRoster()), 10.5f, UiKit.MUTED, false));

        // tracks are not listed as hospitals of their own: each row shows its track names under the hospital
        final List<Integer> ids = a.hospitals();
        for (final int hid : ids) c.addView(hospRow(hid, ids.size() > 1));
        if (ids.isEmpty()) c.addView(txt(Loc.s(R.string.sb_no_hosp), UiKit.T_MICRO, UiKit.MUTED, false));
        TextView newRoster = txt("+ " + Loc.s(R.string.track_new_roster), UiKit.T_MICRO, UiKit.ACC, true);
        newRoster.setPadding(dp(2), dp(6), dp(2), dp(6));
        newRoster.setOnClickListener(v -> a.newRoster());
        a.pressFx(newRoster);
        c.addView(newRoster);

        if (sel >= 0 && ids.contains(sel)) {
            View div = divider();
            c.addView(div);
            TextView lab = txt(Loc.s(R.string.sb_palette), 10.5f, UiKit.MUTED, false);
            lab.setPadding(dp(2), dp(2), dp(2), dp(6));
            c.addView(lab);
            LinearLayout dots = new LinearLayout(a);
            for (final int col : a.PALETTE) {
                final boolean on = a.hospColorRaw(sel) == col;
                android.widget.FrameLayout wrap = new android.widget.FrameLayout(a);
                View dot = new View(a);
                GradientDrawable d = new GradientDrawable();
                d.setShape(GradientDrawable.OVAL);
                d.setColor(col);
                dot.setBackground(d);
                android.widget.FrameLayout.LayoutParams dlp = new android.widget.FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER);
                wrap.addView(dot, dlp);
                if (on) {
                    GradientDrawable ring = new GradientDrawable();
                    ring.setShape(GradientDrawable.OVAL);
                    ring.setColor(Color.TRANSPARENT);
                    ring.setStroke(dp(1), UiKit.TXT);
                    View rv = new View(a);
                    rv.setBackground(ring);
                    wrap.addView(rv, new android.widget.FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
                }
                wrap.setOnClickListener(v -> {
                    a.sp.edit().putInt("hc" + sel, col).apply();
                    a.animNext = false;
                    a.render();
                });
                a.pressFx(wrap);
                LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, dp(22), 1);
                dots.addView(wrap, wl);
            }
            c.addView(dots);
        }
        return c;
    }

    View hospRow(final int hid, final boolean deletable) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(8), dp(6));
        boolean selected = hid == sel;
        // every hospital sits on its own surface, not just the one being edited
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(selected ? UiKit.CARD : UiKit.blend(UiKit.BG, UiKit.CARD, 0.55f));
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), selected ? UiKit.ACC : MainActivity.al(0x33, UiKit.LINE));
        row.setBackground(bg);
        View rail = new View(a);
        GradientDrawable rg = new GradientDrawable();
        rg.setColor(a.hospColor(hid));
        rg.setCornerRadius(dp(2));
        rail.setBackground(rg);
        LinearLayout.LayoutParams railLp = new LinearLayout.LayoutParams(dp(4), dp(35));
        railLp.setMarginEnd(dp(9));
        row.addView(rail, railLp);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        String nm = a.hospNameAr(hid).trim();
        if (nm.length() == 0) nm = Loc.f(R.string.sb_unnamed_n, MainActivity.ar(a.hids().indexOf(hid) + 1));
        TextView name = txt(nm, UiKit.T_BODY, UiKit.TXT, true);
        TextView en = txt(a.hospNameEnShown(hid), 10.5f, UiKit.MUTED, false);
        col.addView(name);
        col.addView(en);
        // a hospital with two work tracks shows both track names on one small line
        if (a.trackOf(hid) >= 0) {
            String tracks = a.trackName(hid) + "  ·  " + a.trackName(a.trackOf(hid));
            col.addView(txt(tracks, 10.5f, UiKit.ACC_INK, false));
        }
        // the work type saved in the edit dialog (hk<h>): shown only once one has been saved for this hospital
        if (a.sp.contains("hk" + hid)) {
            int kindNow = a.sp.getInt("hk" + hid, 0);
            col.addView(txt(Loc.s(kindNow == 1 ? R.string.track_work_contract : R.string.track_work_basic), 10.5f, UiKit.ACC_INK, true));
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
        clp.setMarginStart(dp(2));
        row.addView(col, clp);
        // a small camera button: this month's roster photo for this hospital (yyyy-MM, as RosterPhoto expects)
        android.widget.FrameLayout cam = new android.widget.FrameLayout(a);
        cam.addView(new Glyphs.Icon(a, Glyphs.CAMERA, UiKit.MUTED), new android.widget.FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        cam.setContentDescription(Loc.s(R.string.photo_change));
        cam.setOnClickListener(v -> {
            // the month of the period on screen, not the month of today
            RosterPhoto.open(a, hid, Sync.monthKey(a.periodStart()));
        });
        a.pressFx(cam);
        row.addView(cam, new LinearLayout.LayoutParams(dp(24), dp(24)));
        if (deletable) {
            android.widget.FrameLayout del = new android.widget.FrameLayout(a);
            del.addView(new Glyphs.Icon(a, Glyphs.TRASH, UiKit.MUTED), new android.widget.FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            del.setContentDescription(Loc.s(R.string.sb_delete));
            del.setOnClickListener(v -> confirmDelete(hid));
            a.pressFx(del);
            row.addView(del, new LinearLayout.LayoutParams(dp(24), dp(24)));
        }
        row.setOnClickListener(v -> {
            if (sel == hid) { editHospital(hid); return; }
            sel = hid;
            a.render();
        });
        row.setMinimumHeight(dp(a.tablet() ? 56 : 40));
        a.pressFx(row);
        return row;
    }

    void addHospital() {
        // a fifth hospital in this roster is refused, and nothing at all is written: no record, no setting (item 6)
        int nid = canAddHospital(a);
        if (nid < 0) {
            android.widget.Toast.makeText(a, Loc.s(nid == -1 ? R.string.sb_hosp_max : R.string.sb_hosp_records), android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        List<Integer> all = new ArrayList<>(a.allHids());
        all.add(nid);
        android.content.SharedPreferences.Editor e = a.sp.edit();
        a.putHids(e, all);
        e.putString("h" + nid, "").putString("he" + nid, "").putInt("hr" + nid, a.activeRoster())
                .putInt("hc" + nid, a.PALETTE[nid % a.PALETTE.length]).apply();
        a.hidsC = null;
        sel = nid;
        a.render();
        editHospital(nid);
    }

    void confirmDelete(final int hid) {
        new android.app.AlertDialog.Builder(a)
                .setMessage(Loc.s(R.string.s54))
                .setPositiveButton(Loc.s(R.string.s55), (d, w) -> removeHospital(hid))
                .setNegativeButton(Loc.s(R.string.s8), null).show();
    }

    /**
     * The record a new hospital would get in the roster in front of him: -1 when this roster already holds four,
     * -2 when the phone has no free record left. Pure, so the refusal is testable without a screen.
     */
    static int canAddHospital(DataLayer a) {
        if (a.hids().size() >= DataLayer.MAX_PER_ROSTER) return -1;
        int nid = a.freeHid();
        return nid < 0 ? -2 : nid;
    }

    void removeHospital(int hid) {
        // a hospital's second track goes with it, so no track is left pointing at a record that is gone
        int track = a.trackOf(hid);
        if (track >= 0) a.deleteHospital(track);
        List<Integer> all = new ArrayList<>(a.allHids());
        all.remove((Integer) hid);
        List<Integer> ids = new ArrayList<>(a.hids());
        ids.remove((Integer) hid);
        android.content.SharedPreferences.Editor ed = a.sp.edit();
        a.putHids(ed, all);
        ed.remove("hr" + hid).remove("hk" + hid).remove("h" + hid).remove("hc" + hid).remove("he" + hid)
                .remove("htl_" + hid).remove("hsl_" + hid).remove("htu_" + hid).remove("rate_" + hid).remove("wlh_" + hid);
        String hf = a.sp.getString("hfilt", "");
        hf = hf.replace(String.valueOf(ShiftStore.idChar(hid)), "");
        ed.putString("hfilt", hf);
        for (String k : new ArrayList<>(a.sp.getAll().keySet()))
            if (k.startsWith("ht_" + hid + "_") || k.startsWith("hs_" + hid + "_")) ed.remove(k);
        ed.apply();
        a.db().removeHospital(hid);
        // its roster photos go too, as DataLayer.deleteHospital does
        RosterPhoto.deleteAll(a, hid);
        a.dbChanged();
        a.hidsC = null;
        // the card stays on the hospital he was editing: deleting a different one used to send him back to the first
        sel = ids.isEmpty() ? -1 : (ids.contains(sel) ? sel : ids.get(0));
        a.animNext = false;
        a.render();
    }

    void editHospital(final int hid) {
        LinearLayout box = a.dialogBox();
        final android.app.AlertDialog dlg = a.styled(box);
        box.addView(a.tv(Loc.s(R.string.sb_hosp_name), UiKit.T_TITLE, UiKit.TXT, true));
        final EditText ar = a.field(a.sp.getString("h" + hid, ""), false);
        ar.setHint(Loc.s(R.string.sb_ar_hint));
        final EditText en = a.field(a.sp.getString("he" + hid, ""), false);
        en.setHint(Loc.s(R.string.sb_en_hint));
        box.addView(ar, a.gap());
        box.addView(en, a.gap());
        final TextView preview = a.tv("", UiKit.T_MICRO, UiKit.MUTED, false);
        preview.setPadding(dp(2), 0, dp(2), dp(8));
        box.addView(preview);
        // the work type of this hospital, stored as hk<h>: 0 is basic (assigned), 1 is contract (private)
        box.addView(a.tv(Loc.s(R.string.track_work_type), UiKit.T_MICRO, UiKit.MUTED, true));
        final int[] kind = {a.sp.getInt("hk" + hid, 0)};
        LinearLayout kr = new LinearLayout(a);
        kr.setPadding(0, dp(4), 0, dp(8));
        final TextView kBasic = a.pill(Loc.s(R.string.track_work_basic), UiKit.ACC, kind[0] == 0);
        final TextView kContract = a.pill(Loc.s(R.string.track_work_contract), UiKit.ACC, kind[0] == 1);
        kBasic.setOnClickListener(v -> { kind[0] = 0; a.setPillOn(kBasic, UiKit.ACC, true); a.setPillOn(kContract, UiKit.ACC, false); });
        kContract.setOnClickListener(v -> { kind[0] = 1; a.setPillOn(kBasic, UiKit.ACC, false); a.setPillOn(kContract, UiKit.ACC, true); });
        LinearLayout.LayoutParams k1 = new LinearLayout.LayoutParams(0, -2, 1);
        k1.setMarginEnd(dp(4));
        kr.addView(kBasic, k1);
        kr.addView(kContract, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(kr);
        // two work tracks: the switch adds the second record, or moves its shifts back after asking first
        box.addView(a.tv(Loc.s(R.string.track_two_tracks), UiKit.T_SMALL, UiKit.TXT, true));
        final LinearLayout swSlot = new LinearLayout(a);
        box.addView(swSlot);
        final LinearLayout tracksBox = new LinearLayout(a);
        tracksBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(tracksBox);
        final EditText[] tn = new EditText[2];
        final String[] typed = new String[2];
        final Runnable[] refresh = new Runnable[1];
        final BoolCb[] onTwo = new BoolCb[1];
        refresh[0] = () -> {
            int t = a.trackOf(hid);
            for (int i = 0; i < 2; i++) if (tn[i] != null) typed[i] = tn[i].getText().toString();
            if (t < 0) typed[1] = null;
            swSlot.removeAllViews();
            swSlot.addView(toggle(t >= 0, onTwo[0]));
            tracksBox.removeAllViews();
            tn[0] = null;
            tn[1] = null;
            if (t >= 0) {
                tn[0] = a.field(typed[0] != null ? typed[0] : a.sp.getString("tn" + hid, ""), false);
                tn[0].setHint(Loc.s(R.string.track_name_1));
                tn[1] = a.field(typed[1] != null ? typed[1] : a.sp.getString("tn" + t, ""), false);
                tn[1].setHint(Loc.s(R.string.track_name_2));
                tracksBox.addView(tn[0], a.gap());
                tracksBox.addView(tn[1], a.gap());
            }
        };
        onTwo[0] = on -> {
            if (on) {
                if (a.addTrack(hid) < 0) android.widget.Toast.makeText(a, Loc.s(R.string.track_no_room), android.widget.Toast.LENGTH_LONG).show();
                a.hidsC = null;
                refresh[0].run();
            } else {
                new android.app.AlertDialog.Builder(a)
                        .setMessage(Loc.s(R.string.track_remove_q))
                        .setPositiveButton(Loc.s(R.string.s55), (d, w) -> {
                            int t = a.trackOf(hid);
                            if (t >= 0) {
                                String clash = a.db().moveHospital(t, hid);
                                if (clash != null) android.widget.Toast.makeText(a, Loc.f(R.string.track_clash, clash), android.widget.Toast.LENGTH_LONG).show();
                                else a.deleteHospital(t);
                            }
                            a.hidsC = null;
                            refresh[0].run();
                        })
                        .setNegativeButton(Loc.s(R.string.s8), (d, w) -> refresh[0].run())
                        .show();
            }
        };
        refresh[0].run();
        final Runnable upd = () -> {
            String arNow = ar.getText().toString().trim();
            String enNow = en.getText().toString().trim();
            if (arNow.length() == 0) { preview.setText(""); return; }
            String shown = enNow.length() > 0 ? enNow : HospName.en(a.getResources(), arNow);
            preview.setText(Loc.s(R.string.sb_shows_as) + shown);
        };
        upd.run();
        TextWatcher tw = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
            public void afterTextChanged(Editable e) { upd.run(); }
        };
        ar.addTextChangedListener(tw);
        en.addTextChangedListener(tw);
        TextView save = a.tv(Loc.s(R.string.s27), UiKit.T_BODY, UiKit.ON_ACC, true);
        save.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.ACC);
        g.setCornerRadius(dp(12));
        save.setBackground(g);
        save.setPadding(dp(8), dp(12), dp(8), dp(12));
        save.setOnClickListener(v -> {
            String arName = ar.getText().toString().trim();
            // the same Arabic name in another roster is allowed, but he is told: it is saved either way
            if (arName.length() > 0) {
                for (int o : a.allHids()) {
                    if (o != hid && a.rosterOf(o) != a.rosterOf(hid) && a.sp.getString("h" + o, "").trim().equals(arName)) {
                        android.widget.Toast.makeText(a, Loc.s(R.string.track_dup_roster), android.widget.Toast.LENGTH_LONG).show();
                        break;
                    }
                }
            }
            android.content.SharedPreferences.Editor e = a.sp.edit()
                    .putString("h" + hid, arName)
                    .putString("he" + hid, en.getText().toString().trim())
                    .putInt("hk" + hid, kind[0]);
            int track = a.trackOf(hid);
            if (tn[0] != null) e.putString("tn" + hid, tn[0].getText().toString().trim());
            if (tn[1] != null && track >= 0) e.putString("tn" + track, tn[1].getText().toString().trim());
            e.apply();
            a.hidsC = null;
            dlg.dismiss();
            a.render();
        });
        box.addView(save);
        dlg.show();
        dlg.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }

    // ---------- roster + target ----------
    LinearLayout rosterCard() {
        LinearLayout c = card();
        c.addView(head(Glyphs.TARGET, Loc.s(R.string.sb_roster), null, UiKit.MUTED));
        // the hospital selected at the top is this card's context: one hospital's roster and target, not both
        final List<Integer> ids = a.hids();
        int h = ids.isEmpty() ? -1 : (ids.contains(sel) ? sel : ids.get(0));
        if (h >= 0) {
            TargetCount t = a.target(h);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(4), 0, 0);
            row.addView(txt(a.hospName(h), UiKit.T_SMALL, a.hospText(h), true), new LinearLayout.LayoutParams(0, -2, 1));
            String val = t.isSet() ? DataLayer.shiftsCount(t.value()) : Loc.s(R.string.sb_unset);
            row.addView(txt(val, 12.5f, UiKit.INK2, false));
            c.addView(row);
        }
        c.addView(divider());
        c.addView(kv(Loc.s(R.string.sb_start_day), MainActivity.ar(a.startDay()) + " " + Loc.s(R.string.sb_of_month)));
        c.addView(kv(Loc.s(R.string.sb_day), a.shiftRange(0)));
        c.addView(kv(Loc.s(R.string.sb_night), a.shiftRange(ShiftTimes.NIGHT)));
        double wl = sel >= 0 ? a.weekLimitShifts(sel) : 0;
        c.addView(kv(Loc.s(R.string.sb_week_limit), wl <= 0 ? Loc.s(R.string.sb_open) : DataLayer.shiftsCount(wl)));
        c.setOnClickListener(v -> openPage(PAGE_ROSTER));
        a.pressFx(c);
        return c;
    }

    LinearLayout alertsCard() {
        LinearLayout c = card();
        // the four switches on the page below, nothing else: the count used to come from every alert the app has
        boolean[] st = {a.sp.getBoolean("remind", false), a.sp.getBoolean("remind1h", true),
                a.sp.getBoolean("remindPre", false), a.sp.getBoolean("remindReq", false)};
        int on = 0;
        for (boolean b : st) if (b) on++;
        c.addView(head(Glyphs.BELL, Loc.s(R.string.sb_alerts), null, UiKit.MUTED));
        TextView count = txt(Loc.f(R.string.sb_alerts_line, MainActivity.ar(on), MainActivity.ar(st.length)), UiKit.T_BODY, UiKit.TXT, true);
        count.setPadding(0, dp(6), 0, 0);
        c.addView(count);
        LinearLayout dots = new LinearLayout(a);
        dots.setPadding(0, dp(6), 0, 0);
        for (int i = 0; i < st.length; i++) {
            View d = new View(a);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(st[i] ? UiKit.ACC : UiKit.LINE);
            d.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(8), dp(8));
            lp.setMarginEnd(dp(4));
            dots.addView(d, lp);
        }
        c.addView(dots);
        c.addView(divider());
        // the four switches the reminders page actually has, each with its own state
        c.addView(kv(Loc.s(R.string.sb_prev12), a.sp.getBoolean("remindPre", false) ? Loc.s(R.string.sb_on) : Loc.s(R.string.sb_off)));
        c.addView(kv(Loc.s(R.string.sb_hour_before), a.sp.getBoolean("remind1h", true) ? Loc.s(R.string.sb_on) : Loc.s(R.string.sb_off)));
        c.addView(kv(Loc.s(R.string.sb_tomorrow), a.sp.getBoolean("remind", false) ? Loc.s(R.string.sb_on) : Loc.s(R.string.sb_off)));
        c.addView(kv(Loc.s(R.string.sb_wishes), a.sp.getBoolean("remindReq", false)
                ? Loc.f(R.string.sb_day_n, MainActivity.ar(a.sp.getInt("reqDay", 15))) : Loc.s(R.string.sb_off)));
        c.setOnClickListener(v -> openPage(PAGE_ALERTS));
        a.pressFx(c);
        return c;
    }

    // ---------- look ----------
    LinearLayout lookCard() {
        LinearLayout c = card();
        String cur = UiKit.THEME_NAME[UiKit.concrete(a, UiKit.stored(a.sp))];
        c.addView(head(Glyphs.MOON, Loc.s(R.string.sb_look), cur, UiKit.ACC));
        LinearLayout tiles = new LinearLayout(a);
        tiles.setPadding(0, dp(10), 0, 0);
        final int[] themes = {1, 0, UiKit.THEME_AMOLED};
        // what is on screen now, which for a direction is one of its two sides rather than the row
        final int drawn = UiKit.concrete(a, UiKit.stored(a.sp));
        for (int i = 0; i < themes.length; i++) {
            final int t = themes[i];
            final int idx = i;
            // a direction cannot be named by three fixed tiles, so the tile that is on is the side being drawn and
            // pressing one switches inside the family instead of dropping the direction for a legacy look
            final boolean on = drawn == UiKit.THEME_AMOLED ? i == 2
                    : (i < 2 && (i == 0) == UiKit.LIGHT);   // System resolves when it is drawn, so ask what is drawn
            LinearLayout tile = new LinearLayout(a);
            tile.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(on ? UiKit.ACC_SOFT : UiKit.CARD);
            bg.setCornerRadius(dp(11));
            bg.setStroke(dp(1), on ? UiKit.ACC : UiKit.LINE);
            tile.setBackground(bg);
            tile.setPadding(dp(6), dp(6), dp(6), dp(6));
            int[] prev = UiKit.previewOf(t);
            LinearLayout preview = new LinearLayout(a);
            preview.setOrientation(LinearLayout.VERTICAL);
            preview.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable pg = new GradientDrawable();
            pg.setColor(prev[0]);
            pg.setCornerRadius(dp(7));
            pg.setStroke(dp(1), UiKit.LINE);
            preview.setBackground(pg);
            preview.setPadding(dp(7), dp(6), dp(7), dp(6));
            for (int q = 0; q < 2; q++) {
                View bar = new View(a);
                GradientDrawable b = new GradientDrawable();
                b.setColor(q == 0 ? prev[3] : prev[1]);
                b.setCornerRadius(dp(2));
                bar.setBackground(b);
                LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(q == 0 ? dp(34) : dp(20), dp(4));
                bl.topMargin = q == 0 ? 0 : dp(4);
                preview.addView(bar, bl);
            }
            tile.addView(preview, new LinearLayout.LayoutParams(-1, dp(30)));
            TextView lab = txt(UiKit.THEME_NAME[t], UiKit.T_MICRO, on ? UiKit.ACC_INK : UiKit.MUTED, on);
            lab.setMaxLines(1);
            lab.setPadding(0, dp(4), 0, 0);
            tile.addView(lab);
            tile.setOnClickListener(v -> {
                if (idx == 2) { a.clearThemeSides(); a.themeLive(UiKit.THEME_AMOLED); }
                else a.themeLive(a.familyTheme(idx == 0));
            });
            a.pressFx(tile);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMarginEnd(i < 2 ? dp(6) : 0);
            tiles.addView(tile, lp);
        }
        c.addView(tiles);
        TextView more = txt(Loc.s(R.string.sb_more_themes), 10.5f, UiKit.ACC, false);
        more.setPadding(0, dp(8), 0, 0);
        more.setOnClickListener(v -> a.ex.themeDialog());
        c.addView(more);
        c.addView(divider());
        c.addView(languageSegment());
        return c;
    }

    View languageSegment() {
        LinearLayout seg = new LinearLayout(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(UiKit.S2);
        bg.setCornerRadius(dp(10));
        bg.setStroke(dp(1), UiKit.LINE);
        seg.setBackground(bg);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        final String[] modes = {"ar", "en", "device"};
        final int[] names = {R.string.lang_ar, R.string.lang_en, R.string.lang_dev};
        final String cur = a.sp.getString("lang", "device");
        for (int i = 0; i < 3; i++) {
            final String mode = modes[i];
            boolean on = cur.equals(mode);
            TextView t = txt(Loc.s(names[i]), UiKit.T_MICRO, on ? UiKit.TXT : UiKit.MUTED, on);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(7), 0, dp(7));
            t.setMaxLines(1);
            if (on) {
                GradientDrawable g = new GradientDrawable();
                g.setColor(UiKit.CARD);
                g.setCornerRadius(dp(8));
                g.setStroke(dp(1), UiKit.LINE);
                t.setBackground(g);
            }
            t.setOnClickListener(v -> a.switchLang(mode));
            seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return seg;
    }

    // ---------- backup ----------
    LinearLayout backupCard() {
        LinearLayout c = card();
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.ACC_SOFT);
        g.setCornerRadius(dp(8));
        box.setBackground(g);
        box.addView(new Glyphs.Icon(a, Glyphs.DATABASE, UiKit.ACC), new android.widget.FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER));
        row.addView(box, new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
        clp.setMarginStart(dp(8));
        TextView t = txt(Loc.s(R.string.sb_backup), UiKit.T_BODY, UiKit.TXT, true);
        TextView sub = txt(a.backupLine(), 10.5f, UiKit.MUTED, false);
        col.addView(t);
        col.addView(sub);
        col.setOnClickListener(v -> openPage(PAGE_BACKUP));
        row.addView(col, clp);
        LinearLayout btns = new LinearLayout(a);
        TextView save = button(Loc.s(R.string.sb_save_now), true, a::backup);
        TextView restore = button(Loc.s(R.string.sb_restore), false, a::pickBackup);
        btns.addView(save);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
        rlp.setMarginStart(dp(6));
        btns.addView(restore, rlp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.setMarginStart(dp(10));
        row.addView(btns, blp);
        c.addView(row);
        return c;
    }

    // ---------- pages ----------
    void openPage(int p) { a.openPage(p); }

    /** A short warning for the first week of the period on screen that runs over its hospital's weekly limit. */
    void warnOverWeek() {
        Calendar ps = a.periodStart(), pe = a.periodEnd();
        Calendar ws = (Calendar) ps.clone();
        ws.add(Calendar.DAY_OF_MONTH, -((ps.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7));
        while (!ws.after(pe)) {
            int[] hours = new int[DataLayer.MAX_IDS];
            Calendar d = (Calendar) ws.clone();
            for (int i = 0; i < 7; i++, d.add(Calendar.DAY_OF_MONTH, 1))
                for (int[] x : a.shiftsOnL("d_", MainActivity.key(d)))
                    if (!MainActivity.off(x[0]) && !(x.length > 2 && ShiftStore.noWork(x[2])) && x[1] >= 0 && x[1] < DataLayer.MAX_IDS)
                        hours[x[1]] += MainActivity.KIND_HOURS[x[0]];
            int over = Extras.overWeekLimit(a, hours);
            if (over >= 0) {
                android.widget.Toast.makeText(a, Loc.f(R.string.k203, a.ex.dl(ws), DataLayer.shiftsCount(a.weekLimitShifts(over))),
                        android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            ws.add(Calendar.DAY_OF_MONTH, 7);
        }
    }

    void rosterPage(LinearLayout root) {
        // the hospitals card first: add, rename, colour, delete and the roster photo are all reached from here
        root.addView(hospCard(), fullLp());
        List<Integer> ids = a.hids();
        if (ids.isEmpty()) return;
        if (sel < 0 || !ids.contains(sel)) sel = ids.get(0);
        final int h = sel;
        final TargetCount t0 = a.target(h);

        LinearLayout tc = card();
        tc.addView(head(Glyphs.TARGET, Loc.s(R.string.sb_target), a.hospName(h), a.hospText(h)));
        // which hospital this card edits, as chips across the top of it. The name on the head is a caption, so the
        // only way to reach the second hospital's target was one screen back on the board's hospitals card, and
        // from here the card looked as if صيدناوي were the only hospital he had.
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(a);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(a);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        chipRow.setPadding(0, dp(2), 0, dp(2));
        for (final int id : ids) {
            String sn = a.hospNameShort(id).trim();
            if (sn.length() == 0) sn = a.hospName(id);
            TextView p = a.pill(sn, UiKit.GREEN, id == h);
            p.setTextSize(sp(UiKit.T_SMALL));
            p.setContentDescription(Loc.s(R.string.sb_target) + " " + a.hospName(id));
            p.setOnClickListener(v -> {
                if (sel == id) return;
                sel = id;
                a.animNext = false;
                a.render();
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
            plp.setMarginEnd(dp(6));
            chipRow.addView(p, plp);
        }
        hsv.addView(chipRow);
        LinearLayout.LayoutParams hsvLp = new LinearLayout.LayoutParams(-1, -2);
        hsvLp.topMargin = dp(2);
        tc.addView(hsv, hsvLp);
        // the count he types is the target, and the chips only say what one shift is worth here: a chip never
        // rewrites the count (rule 3). The sheet on Today saves through the same two calls, so both agree.
        final EditText es = a.field(t0.isSet() ? DataLayer.numLoc(t0.value()) : "", true);
        es.setContentDescription(Loc.s(R.string.target_shifts));
        tc.addView(es, a.gap());
        LinearLayout ur = new LinearLayout(a);
        final TextView[] pills = new TextView[DataLayer.UNITS.length];
        for (int i = 0; i < pills.length; i++) {
            final int u = DataLayer.UNITS[i];
            final TextView p = a.pill(MainActivity.ar(u) + Loc.s(R.string.target_unit_h), UiKit.GREEN, a.unitOf(h) == u);
            p.setTextSize(sp(UiKit.T_SMALL));
            pills[i] = p;
            p.setOnClickListener(v -> {
                a.setUnit(h, u);
                for (int q = 0; q < pills.length; q++) a.setPillOn(pills[q], UiKit.GREEN, DataLayer.UNITS[q] == u);
                a.animNext = false;
            });
            ur.addView(p, a.weight());
        }
        tc.addView(ur);
        // saved when he leaves the box or presses done, not on every keystroke. A value that is not a count yet (half
        // typed, or a stray letter) is not saved as no target: the box says so and the saved target stays what it was
        final String[] shownTarget = {es.getText().toString()};
        es.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) return;
            String now = es.getText().toString();
            if (now.equals(shownTarget[0])) return;
            TargetCount t = TargetCount.parse(now);
            if (t == null) { es.setError(Loc.s(R.string.target_bad)); return; }
            es.setError(null);
            shownTarget[0] = now;
            a.setTarget(h, t);
            a.animNext = false;
        });
        es.setOnEditorActionListener((tv, actionId, ev) -> { es.clearFocus(); return true; });
        root.addView(tc, fullLp());

        LinearLayout cc = card();
        cc.addView(head(Glyphs.CYCLE, Loc.s(R.string.sb_cycle), null, UiKit.MUTED));
        final EditText sd = a.field(MainActivity.ar(a.startDay()), true);
        cc.addView(a.valueRow(Loc.s(R.string.s58s), sd));
        sd.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
            public void afterTextChanged(Editable e) {
                int v = intOf(e.toString(), 1);
                if (v < 1) v = 1;
                if (v > 28) v = 28;
                a.sp.edit().putInt("startday", v).apply();
                a.periodOffset = a.reqMode ? 1 : 0;
            }
        });
        // typed and shown in shifts, kept in hours at each hospital's own unit; empty means no weekly limit, which
        // is what the board card calls مفتوح, and a 0 in the box read like a real limit
        final double wl0 = a.weekLimitShifts(h);
        final EditText wl = a.field(wl0 > 0 ? DataLayer.unitNum(wl0) : "", true);
        cc.addView(a.valueRow(Loc.s(R.string.s59s), wl));
        // saved when he leaves the box or presses done, not on every keystroke
        final String[] shownLimit = {wl.getText().toString()};
        wl.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) return;
            String now = wl.getText().toString();
            if (now.equals(shownLimit[0])) return;
            TargetCount t = TargetCount.parse(now);
            if (t == null) { wl.setError(Loc.s(R.string.target_bad)); return; }
            wl.setError(null);
            shownLimit[0] = now;
            a.setWeekLimit(t.value());
            warnOverWeek();
        });
        wl.setOnEditorActionListener((tv, actionId, ev) -> { wl.clearFocus(); return true; });
        root.addView(cc, fullLp());

        LinearLayout sc = card();
        sc.addView(head(Glyphs.CLOCK, Loc.s(R.string.shift_times), null, UiKit.MUTED));
        sc.addView(txt(Loc.s(R.string.shift_times_hint), UiKit.T_MICRO, UiKit.MUTED, false));
        // one head over each column, so every box on the page says what it holds
        LinearLayout hdr = new LinearLayout(a);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setPadding(0, dp(10), 0, 0);
        hdr.addView(new android.view.View(a), new LinearLayout.LayoutParams(0, 1, 1));
        hdr.addView(colHead(Loc.s(R.string.roster_start)), colLp());
        hdr.addView(colHead(Loc.s(R.string.roster_end)), colLp());
        sc.addView(hdr);
        for (int k = 0; k < 10; k++) {
            if (!ShiftTimes.timed(k) || ShiftStore.retired(k)) continue;
            final boolean combo = (k == ShiftTimes.AC || k == ShiftTimes.BC);
            LinearLayout rowT = new LinearLayout(a);
            rowT.setGravity(Gravity.CENTER_VERTICAL);
            rowT.setPadding(0, dp(6), 0, 0);
            LinearLayout nameCol = new LinearLayout(a);
            nameCol.setOrientation(LinearLayout.VERTICAL);
            nameCol.addView(txt(MainActivity.KIND_NAME[k], UiKit.T_BODY, UiKit.TXT, true));
            // AC is A then the night and BC is B then the night, so their start is the first half's start.
            // The row says that instead of showing one box where the other rows show two.
            final int first = combo ? (k == ShiftTimes.AC ? ShiftTimes.A : ShiftTimes.B) : -1;
            if (combo) nameCol.addView(txt(Loc.f(R.string.roster_combo_note, MainActivity.KIND_NAME[first]), UiKit.T_MICRO, UiKit.MUTED, false));
            // name at the leading edge, the two columns at the trailing edge, the slack in between: the same
            // arrangement on every row whether or not the row has an editable start hour
            rowT.addView(nameCol);
            rowT.addView(new android.view.View(a), new LinearLayout.LayoutParams(0, 1, 1));
            if (combo) {
                TextView st = txt(TodayScreen.hhmm(ShiftTimes.start(first)), UiKit.T_BODY, UiKit.MUTED, false);
                st.setGravity(Gravity.CENTER);
                rowT.addView(st, colLp());
            } else {
                final int kk = k;
                final EditText e1 = a.field(MainActivity.ar(ShiftTimes.start(k) / 60), true);
                e1.setContentDescription(Loc.f(R.string.roster_start_of, MainActivity.KIND_NAME[k]));
                e1.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
                    public void onTextChanged(CharSequence s, int st, int b, int c) {}
                    public void afterTextChanged(Editable e) {
                        int v = intOf(e.toString(), ShiftTimes.start(kk) / 60);
                        if (v < 0) v = 0;
                        if (v > 23) v = 23;
                        a.sp.edit().putInt("st_" + kk, v * 60).apply();
                        a.applyTimes(a.sp);
                    }
                });
                rowT.addView(e1, colLp());
            }
            // the end on the clock, not a length: the length is worked out from the two times and never written
            // (decision 9). The stored value stays the length, so every count it feeds is the same as before.
            if (combo) {
                TextView en = txt(TodayScreen.hhmm(ShiftStore.END_MIN[k]), UiKit.T_BODY, UiKit.MUTED, false);
                en.setGravity(Gravity.CENTER);
                rowT.addView(en, colLp());
            } else {
                final int kk = k;
                final EditText e2 = a.field(MainActivity.ar(ShiftTimes.endHour(k)), true);
                e2.setContentDescription(Loc.f(R.string.roster_end_of, MainActivity.KIND_NAME[k]));
                e2.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
                    public void onTextChanged(CharSequence s, int st, int b, int c) {}
                    public void afterTextChanged(Editable e) {
                        int v = intOf(e.toString(), ShiftTimes.endHour(kk));
                        if (v < 0) v = 0;
                        if (v > 23) v = 23;
                        a.sp.edit().putInt("sh_" + kk, ShiftTimes.lengthTo(kk, v)).apply();
                        a.applyTimes(a.sp);
                    }
                });
                rowT.addView(e2, colLp());
            }
            sc.addView(rowT);
        }
        root.addView(sc, fullLp());
    }

    /** Reads a number the way he types it: Arabic-Indic digits included, since the fields are filled with them. */
    static String plainDigits(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + ch - '\u0660'));
            else if (ch >= '\u06F0' && ch <= '\u06F9') b.append((char) ('0' + ch - '\u06F0'));
            else b.append(ch);
        }
        return b.toString();
    }

    static int intOf(String s, int dflt) {
        try { return Integer.parseInt(plainDigits(s).trim()); } catch (Exception e) { return dflt; }
    }

    void alertsPage(LinearLayout root) {
        LinearLayout c = card();
        c.addView(head(Glyphs.BELL, Loc.s(R.string.sb_alerts), null, UiKit.MUTED));
        // A refused notification permission is a reminder that fires and says nothing at all, so the page says
        // that plainly while it is missing instead of leaving the switches below looking like they work.
        if (!Reminder.canNotify(a) && android.os.Build.VERSION.SDK_INT >= 33) {
            LinearLayout ntf = new LinearLayout(a);
            ntf.setOrientation(LinearLayout.VERTICAL);
            LinearLayout nl = new LinearLayout(a);
            nl.setGravity(Gravity.CENTER_VERTICAL);
            nl.setMinimumHeight(a.dp(46));
            nl.addView(a.tv(Loc.s(R.string.notif_row), 14, UiKit.TXT, false), new LinearLayout.LayoutParams(0, -2, 1));
            nl.addView(a.tv(Loc.en ? "\u203a" : "\u2039", 20, UiKit.MUTED, false));
            ntf.addView(nl);
            ntf.addView(a.note(Loc.s(R.string.notif_hint)));
            ntf.setOnClickListener(v -> a.askNotifications());
            a.pressFx(ntf);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
            nlp.topMargin = a.dp(10);
            c.addView(ntf, nlp);
        }
        final Runnable save = () -> a.rescheduleReminders();
        final boolean[] pre = {a.sp.getBoolean("remind", false)};
        c.addView(a.switchRow(Loc.s(R.string.s61), pre, () -> {
            a.sp.edit().putBoolean("remind", pre[0]).apply();
            save.run();
        }));
        final boolean[] one = {a.sp.getBoolean("remind1h", true)};
        c.addView(a.switchRow(Loc.s(R.string.pre_1h_toggle), one, () -> {
            a.sp.edit().putBoolean("remind1h", one[0]).apply();
            save.run();
        }));
        final boolean[] req = {a.sp.getBoolean("remindReq", false)};
        c.addView(a.switchRow(Loc.s(R.string.s63), req, () -> {
            a.sp.edit().putBoolean("remindReq", req[0]).apply();
            save.run();
        }));
        final boolean[] twelve = {a.sp.getBoolean("remindPre", false)};
        c.addView(a.switchRow(Loc.s(R.string.sb_prev12), twelve, () -> {
            a.sp.edit().putBoolean("remindPre", twelve[0]).apply();
            save.run();
        }));
        final EditText rd = a.field(MainActivity.ar(a.sp.getInt("reqDay", 15)), true);
        c.addView(a.valueRow(Loc.s(R.string.s64s), rd));
        rd.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c2, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c2) {}
            public void afterTextChanged(Editable e) {
                int v = intOf(e.toString(), 15);
                if (v < 1) v = 1;
                if (v > 28) v = 28;
                a.sp.edit().putInt("reqDay", v).apply();
                a.rescheduleReminders();
            }
        });
        // The phone's own battery saving is what actually kills alarms, and no app can lift it without a tap.
        // The offer is only there while there is something to do: once the app is exempt it goes, and on a phone
        // that keeps its own autostart switch the row becomes that step instead of repeating the first one.
        boolean askExempt = !Awake.exempt(a);
        // by capability: whatever this phone can actually open, no brand list and no dead row
        Intent maker = askExempt ? null : Awake.secondStep(a);
        if (askExempt || maker != null) {
            LinearLayout batt = new LinearLayout(a);
            batt.setOrientation(LinearLayout.VERTICAL);
            LinearLayout bl = new LinearLayout(a);
            bl.setGravity(Gravity.CENTER_VERTICAL);
            bl.setMinimumHeight(a.dp(46));
            bl.addView(a.tv(Loc.s(askExempt ? R.string.batt_row : R.string.batt_oem_row), 14, UiKit.TXT, false), new LinearLayout.LayoutParams(0, -2, 1));
            bl.addView(a.tv(Loc.en ? "\u203a" : "\u2039", 20, UiKit.MUTED, false));
            batt.addView(bl);
            batt.addView(a.note(Loc.s(askExempt ? R.string.batt_hint : R.string.batt_oem)));
            batt.setOnClickListener(v -> { if (askExempt) Awake.ask(a); else Awake.open(a); });
            a.pressFx(batt);
            LinearLayout.LayoutParams battLp = new LinearLayout.LayoutParams(-1, -2);
            battLp.topMargin = a.dp(14);
            c.addView(batt, battLp);
        }
        // A second, separate answer the phone owes us: exact alarms. Without it every reminder is booked
        // inexactly, so the row is there while the permission is missing and gone once it is granted.
        if (!Awake.exactOk(a)) {
            LinearLayout ex = new LinearLayout(a);
            ex.setOrientation(LinearLayout.VERTICAL);
            LinearLayout el = new LinearLayout(a);
            el.setGravity(Gravity.CENTER_VERTICAL);
            el.setMinimumHeight(a.dp(46));
            el.addView(a.tv(Loc.s(R.string.exact_row), 14, UiKit.TXT, false), new LinearLayout.LayoutParams(0, -2, 1));
            el.addView(a.tv(Loc.en ? "\u203a" : "\u2039", 20, UiKit.MUTED, false));
            ex.addView(el);
            ex.addView(a.note(Loc.s(R.string.exact_hint)));
            // a phone with no exact-alarm page gets told so: opening the battery page instead let him believe
            // he had granted exact alarms when all he had granted was a battery exemption
            ex.setOnClickListener(v -> {
                if (Awake.askExact(a)) return;
                android.widget.Toast.makeText(a, Loc.s(R.string.exact_no_page), android.widget.Toast.LENGTH_LONG).show();
            });
            a.pressFx(ex);
            LinearLayout.LayoutParams exLp = new LinearLayout.LayoutParams(-1, -2);
            exLp.topMargin = a.dp(10);
            c.addView(ex, exLp);
        }
        root.addView(c, fullLp());
    }

    void lookPage(LinearLayout root) {
        LinearLayout c = card();
        // the page is called Look, so this row says what the switch does instead of repeating the title
        final boolean[] dark = {!UiKit.LIGHT};
        c.addView(a.switchRow(Loc.s(R.string.look_daynight), dark, () -> a.switchTheme(!UiKit.LIGHT)));
        final int curRow = UiKit.pickRowOf(UiKit.norm(UiKit.stored(a.sp)));
        for (int ti = 0; ti < UiKit.PICK.length; ti++) {
            // the picker's rows: a direction is one choice, and its night side follows the phone
            final int t = UiKit.PICK[ti];
            final boolean on = curRow == ti;
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(40));
            row.setPadding(dp(6), dp(4), dp(6), dp(4));
            if (on) {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(UiKit.ACC_SOFT);
                bg.setCornerRadius(dp(10));
                row.setBackground(bg);
            }
            int[] prev = UiKit.previewOf(UiKit.concrete(a, t));
            View dot = new View(a);
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(prev[0]);
            dg.setStroke(dp(1), UiKit.LINE);
            dot.setBackground(dg);
            row.addView(dot, new LinearLayout.LayoutParams(dp(16), dp(16)));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
            tl.setMarginStart(dp(9));
            row.addView(txt(UiKit.THEME_NAME[t], UiKit.T_SMALL, on ? UiKit.ACC_INK : UiKit.TXT, on), tl);
            if (on) row.addView(new Glyphs.Icon(a, Glyphs.CHECK, UiKit.ACC), new LinearLayout.LayoutParams(dp(16), dp(16)));
            row.setOnClickListener(v -> a.pickTheme(t));
            a.pressFx(row);
            c.addView(row);
        }
        root.addView(c, fullLp());

        LinearLayout more = card();
        final boolean[] sbg = {a.sp.getBoolean("staticBg", false)};
        more.addView(a.switchRow(Loc.s(R.string.s65), sbg, () -> {
            a.sp.edit().putBoolean("staticBg", sbg[0]).apply();
            if (a.aurora != null) { a.aurora.stop(); a.aurora.start(); }
        }));
        root.addView(more, fullLp());

        LinearLayout lang = card();
        lang.addView(head(Glyphs.PALETTE, Loc.s(R.string.lang_label), null, UiKit.MUTED));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        lang.addView(languageSegment(), lp);
        root.addView(lang, fullLp());
    }

    void backupPage(LinearLayout root) {
        LinearLayout c = card();
        c.addView(head(Glyphs.DATABASE, Loc.s(R.string.sb_backup), null, UiKit.MUTED));
        TextView sub = txt(a.backupLine(), 10.5f, UiKit.MUTED, false);
        sub.setPadding(0, dp(4), 0, dp(6));
        c.addView(sub);
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, dp(4), 0, 0);
        row.addView(button(Loc.s(R.string.sb_save_now), true, a::backup), a.weight());
        TextView restore = button(Loc.s(R.string.sb_restore), false, a::pickBackup);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(0, -2, 1);
        rl.setMarginStart(dp(6));
        row.addView(restore, rl);
        c.addView(row);
        root.addView(c, fullLp());

        LinearLayout auto = card();
        final boolean[] ab = {a.sp.getBoolean("autoBackup", false)};
        auto.addView(a.switchRow(Loc.s(R.string.auto_backup), ab,
                () -> a.sp.edit().putBoolean("autoBackup", ab[0]).apply()));
        TextView pick = button(Loc.s(R.string.pick_folder), false, a::pickBackupFolder);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2);
        pl.topMargin = dp(8);
        auto.addView(pick, pl);
        auto.addView(a.note(Loc.s(R.string.folder_note)));
        root.addView(auto, fullLp());
    }
}
