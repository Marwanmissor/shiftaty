package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;
import java.util.List;

/**
 * Tab 1: what matters today, in the shape the direction sheets drew it.
 *
 * One card for the shift in hand (which shift, when it starts or ends, how long it is, and the two chips he
 * reaches for: his attendance and the nap window), the prayer strip with the coming prayer lit, and one line
 * for the two hospitals' balances. The week strip, the next-shift card and the fatigue card that 4.4.4 stacked
 * here are gone from this screen because the sheets do not show them; the month, the stats and the day sheet
 * still carry that information.
 */
class TodayScreen extends Screen {
    TodayScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        Calendar td = a.today();
        root.addView(topRow(td));
        root.addView(heroCard(td));
        root.addView(prayerCard(td));
        root.addView(balanceCard(td));
    }

    /**
     * The bismillah as one quiet line, then the day's name with the date beside it and the one round button that
     * flips the look. The sheet sets the date in the header; the name alone said which screen he was on but not
     * which day he was looking at.
     */
    View topRow(Calendar td) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(2), dp(6), dp(2), dp(2));
        col.addView(a.tv(Loc.s(R.string.bismillah), UiKit.T_MICRO, MainActivity.MUTED, false));

        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, 0);
        TextView t = a.tv(Loc.s(R.string.k53), UiKit.T_TITLE, MainActivity.TXT, true);
        t.setTypeface(Fonts.title());
        row.addView(t);
        int wd = (td.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        TextView date = a.tv(MainActivity.DAYS[wd] + " " + MainActivity.ar(td.get(Calendar.DAY_OF_MONTH)) + " "
                + MainActivity.MONTHS[td.get(Calendar.MONTH)], UiKit.T_SMALL, MainActivity.MUTED, false);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, -2, 1);
        dlp.setMarginStart(dp(10));
        row.addView(date, dlp);
        row.addView(a.themeToggle(), new LinearLayout.LayoutParams(dp(38), dp(38)));
        col.addView(row);
        return col;
    }

    /**
     * The shift in hand: the one running now, or the next one to come. A day with nothing on it still gets the
     * card, because "no shift today" is the answer he opens the app for.
     */
    View heroCard(Calendar td) {
        final long now = System.currentTimeMillis();
        int[] cur = null, soon = null;
        long cs = 0, ce = 0, ss = 0;
        Calendar soonDay = null;
        Calendar y = (Calendar) td.clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        for (int[] s : work(y)) {                       // last night's shift, when it runs into this morning
            long st = at(y, ShiftStore.START_MIN[s[0]]), en = at(y, ShiftStore.END_MIN[s[0]]);
            if (st <= now && now < en) { cur = s; cs = st; ce = en; }
        }
        for (int[] s : work(td)) {
            long st = at(td, ShiftStore.START_MIN[s[0]]), en = at(td, ShiftStore.END_MIN[s[0]]);
            if (st <= now && now < en) { if (cur == null || st > cs) { cur = s; cs = st; ce = en; } }
            else if (st > now && (soon == null || st < ss)) { soon = s; ss = st; soonDay = td; }
        }
        if (cur == null && soon == null) {              // nothing left today: the next shift inside the period
            Calendar d = (Calendar) td.clone();
            for (int i = 0; i < 40 && soon == null; i++, d.add(Calendar.DAY_OF_MONTH, 1)) {
                long best = Long.MAX_VALUE;
                for (int[] s : work(d)) {
                    long st = at(d, ShiftStore.START_MIN[s[0]]);
                    if (st > now && st < best) { best = st; soon = s; }
                }
                if (soon != null) { ss = best; soonDay = (Calendar) d.clone(); }
            }
        }

        LinearLayout c = a.card(0);
        if (cur == null && soon == null) {
            c.addView(a.tv(Loc.s(R.string.tc_today), UiKit.T_MICRO, MainActivity.MUTED, true));
            TextView off = a.tv(Loc.s(R.string.tc_off), UiKit.T_DISPLAY, MainActivity.TXT, true);
            off.setTypeface(Fonts.title());
            off.setPadding(0, dp(6), 0, dp(2));
            c.addView(off);
            c.addView(a.tv(Loc.s(R.string.tc_rest), UiKit.T_SMALL, MainActivity.MUTED, false));
            return c;
        }

        final boolean running = cur != null;
        final int[] s = running ? cur : soon;
        final Calendar day = running ? td : (soonDay == null ? td : soonDay);
        final long when = running ? ce : ss;

        // the caption: whose shift this is, at the caption step
        LinearLayout cap = new LinearLayout(a);
        cap.setGravity(Gravity.CENTER_VERTICAL);
        cap.addView(a.tv(Loc.s(running ? R.string.tc_today : R.string.tc_next), UiKit.T_MICRO, MainActivity.MUTED, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView hp = a.tv("● " + a.hospName(s[1]), UiKit.T_MICRO, a.hospText(s[1]), true);
        hp.setMaxLines(1);
        hp.setEllipsize(android.text.TextUtils.TruncateAt.END);
        cap.addView(hp);
        TextView code = a.chip(MainActivity.KIND_NAME[s[0]] + " ●", UiKit.al(0x14, MainActivity.CYAN), MainActivity.TXT, true);
        LinearLayout.LayoutParams cp0 = new LinearLayout.LayoutParams(-2, -2);
        cp0.setMarginStart(dp(10));
        cap.addView(code, cp0);
        c.addView(cap);

        // the body: the shift itself on the start side, the countdown on the end side, the way the sheet sets it
        LinearLayout body = new LinearLayout(a);
        body.setGravity(Gravity.TOP);
        body.setPadding(0, dp(8), 0, 0);
        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);
        // the two clock times get a box of their own set left to right: the isolate wrapped around them inside an
        // Arabic paragraph is not honoured on his phone, so a shift running 20:00 to 08:00 printed as
        // "(08:00 - 20:00)" while the countdown beside it ended at 08:00. The name keeps the paragraph direction
        // of the screen; only the numbers are pinned.
        LinearLayout shiftLine = new LinearLayout(a);
        shiftLine.setGravity(Gravity.CENTER_VERTICAL);
        TextView kindTv = a.tv(MainActivity.KIND_NAME[s[0]], UiKit.T_DISPLAY, MainActivity.TXT, true);
        kindTv.setTypeface(Fonts.title());
        kindTv.setMaxLines(1);
        kindTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        kindTv.setIncludeFontPadding(false);
        shiftLine.addView(kindTv);
        // the range is a row laid out left to right, and each clock in it is pinned too. Setting the text
        // direction alone was not enough: the row itself sat in the Arabic container, so its children were placed
        // right to left and the second clock came first on screen. Layout direction on the row fixes the order;
        // text direction on each clock keeps the digits and the colon inside it from being reordered.
        LinearLayout timesRow = new LinearLayout(a);
        timesRow.setOrientation(LinearLayout.HORIZONTAL);
        timesRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        timesRow.setGravity(Gravity.CENTER_VERTICAL);
        timesRow.addView(clock(a, hhmm(ShiftStore.START_MIN[s[0]])));
        timesRow.addView(clock(a, "–"));
        timesRow.addView(clock(a, hhmm(ShiftStore.END_MIN[s[0]])));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.setMarginStart(dp(10));
        shiftLine.addView(timesRow, tlp);
        left.addView(shiftLine);
        int wd = (day.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        String dl = MainActivity.DAYS[wd] + " " + MainActivity.ar(day.get(Calendar.DAY_OF_MONTH)) + " "
                + MainActivity.MONTHS[day.get(Calendar.MONTH)] + "  ·  "
                + Loc.f(R.string.tod_duration, a.numLoc(MainActivity.KIND_HOURS[s[0]]));
        TextView sub = a.tv(dl, UiKit.T_SMALL, MainActivity.MUTED, false);
        sub.setPadding(0, dp(4), 0, 0);
        left.addView(sub);
        body.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

        // the countdown: a small label over the clock, kept current while the screen is open
        LinearLayout right = new LinearLayout(a);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);
        TextView lab = a.tv(Loc.s(running ? R.string.tod_ends : R.string.tod_in), UiKit.T_MICRO, MainActivity.MUTED, false);
        final TextView clock = a.tv("", UiKit.T_TITLE, running ? MainActivity.GREEN : MainActivity.CYAN, true);
        clock.setIncludeFontPadding(false);
        clock.setTypeface(Fonts.title());
        live(clock, () -> countdown(when - System.currentTimeMillis()), when);
        lab.setPadding(0, 0, 0, dp(2));
        right.addView(lab);
        right.addView(clock);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
        rp.setMarginStart(dp(12));
        body.addView(right, rp);
        // the row is told to fill the card: left to wrap, it measured wider than the card and drew the countdown
        // past the card's own padding, so the clock sat on the edge
        c.addView(body, new LinearLayout.LayoutParams(-1, -2));

        c.addView(a.rule());

        // the two chips: his attendance, and the nap window when this shift has one
        LinearLayout chips = new LinearLayout(a);
        chips.setPadding(0, dp(8), 0, 0);
        int stv = s.length > 2 ? s[2] : 0;
        if (true) {
            TextView ch = a.chip(Loc.f(R.string.tod_attend, stv != 0 ? MainActivity.stText(stv) : Loc.s(R.string.tod_unset)),
                    stv != 0 ? UiKit.al(0x16, MainActivity.CYAN) : UiKit.al(0x0E, MainActivity.TXT), MainActivity.TXT, true);
            ch.setOnClickListener(v -> a.dayDialog(day));
            a.pressFx(ch);
            chips.addView(ch);
        }
        final int nap = ShiftStore.napOf(s);
        if (nap >= 0) {
            String win = Loc.s(nap == 0 ? R.string.nap_window_1 : R.string.nap_window_2);
            TextView ch = a.chip(Loc.f(R.string.tod_nap, win, a.numLoc(ShiftStore.NAP_HOURS)), UiKit.al(0x14, MainActivity.AMBER), MainActivity.TXT, true);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.setMarginStart(dp(8));
            ch.setOnClickListener(v -> a.dayDialog(day));
            a.pressFx(ch);
            chips.addView(ch, p);
        }
        if (chips.getChildCount() > 0) c.addView(chips);
        return c;
    }

    /**
     * The two hospitals' balances on one line, then the rest the nap windows have earned in this period. The
     * figure is the same one the day sheet writes, counted the same way, so the two screens never disagree.
     */
    View balanceCard(Calendar td) {
        LinearLayout c = a.card(0);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), td);
        List<Integer> hs = a.hids();
        for (int i = 0; i < hs.size() && i < 2; i++) {
            int h = hs.get(i);
            double done = g.hd[h], plan = g.hh[h];
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            if (i > 0) row.setPadding(0, dp(5), 0, 0);
            TextView t = a.tv("● " + a.hospName(h), UiKit.T_SMALL, a.hospText(h), true);
            t.setMaxLines(1);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            // the figure carries its unit, and a hospital with no target shows only what is worked
            String num = plan > 0 ? Loc.f(R.string.tod_of, a.numLoc(done), a.numLoc(plan)) : Loc.f(R.string.k35, a.numLoc(done));
            TextView v = a.tv(num, UiKit.T_SMALL, MainActivity.TXT, true);
            v.setMaxLines(1);
            row.addView(v);
            c.addView(row);
        }
        double napH = 0;
        Calendar d = (Calendar) a.periodStart().clone();
        while (!d.after(a.periodEnd())) {
            for (int[] s : a.shiftsOnL("d_", MainActivity.key(d)))
                if (ShiftStore.napOf(s) >= 0) napH += ShiftStore.NAP_HOURS;
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        TextView note = a.tv(Loc.f(R.string.tod_rest, (napH > 0 ? "+" : "") + a.hrs(napH)), UiKit.T_MICRO, MainActivity.MUTED, false);
        note.setPadding(0, dp(6), 0, 0);
        c.addView(note);
        return c;
    }

    interface Txt { String get(); }

    /** Keeps a line of text current while it is on screen (every 30 s); stops by itself when the screen is rebuilt. */
    void live(final TextView t, final Txt f) { live(t, f, 0); }

    /**
     * The same, for a clock counting down to `zeroAt`: it ticks every second once the last two minutes are left,
     * and when the moment passes the screen is drawn again instead of leaving "00:00" on a card that still says
     * the shift is coming. Before this the count sat at 00:00 until he left the screen and came back.
     */
    void live(final TextView t, final Txt f, final long zeroAt) {
        t.setText(f.get());
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            if (!t.isAttachedToWindow()) return;
            long left = zeroAt > 0 ? zeroAt - System.currentTimeMillis() : Long.MAX_VALUE;
            if (zeroAt > 0 && left <= 0) {
                // the moment passed: the card's whole state is wrong now, not just the digits
                try { a.render(); } catch (Throwable ignored) {}
                return;
            }
            t.setText(f.get());
            t.postDelayed(tick[0], left < 120000 ? 1000 : 30000);
        };
        t.postDelayed(tick[0], zeroAt > 0 && zeroAt - System.currentTimeMillis() < 120000 ? 1000 : 30000);
    }

    /** Milliseconds of `minutes` past midnight of day d (may pass 1440 for a shift that runs into the next morning). */
    /** One clock value in a box that is left to right both in layout and in text. */
    TextView clock(MainActivity a, String t) {
        TextView v = a.tv(t, UiKit.T_TITLE, MainActivity.MUTED, false);
        v.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        v.setTextDirection(View.TEXT_DIRECTION_LTR);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMaxLines(1);
        v.setIncludeFontPadding(false);
        v.setPadding(dp(3), 0, dp(3), 0);
        return v;
    }

    static long at(Calendar d, int minutes) {
        Calendar c = (Calendar) d.clone();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.MINUTE, minutes);
        return c.getTimeInMillis();
    }

    static String hhmm(int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        return Extras.arDigits((m / 60 < 10 ? "0" : "") + (m / 60) + ":" + (m % 60 < 10 ? "0" : "") + (m % 60));
    }

    String range(int kind) { return Loc.f(R.string.range_fmt, hhmm(ShiftStore.START_MIN[kind]), hhmm(ShiftStore.END_MIN[kind])); }

    String left(long ms) {
        long mins = Math.max(1, ms / 60000L);
        long d = mins / 1440, h = (mins % 1440) / 60, m = mins % 60;
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append(Loc.plural((int) d, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many));
        if (h > 0) sb.append(sb.length() > 0 ? (Loc.en ? " " : " و") : "").append(a.ar((int) h)).append(Loc.s(R.string.cd_h));
        if (m > 0 || sb.length() == 0) sb.append(sb.length() > 0 ? " " : "").append(a.ar((int) m)).append(Loc.s(R.string.cd_m));
        return sb.toString();
    }

    /** How long is left, as a clock: 00:45, and 1 ي 04:00 once it passes a day. */
    String countdown(long ms) {
        long mins = Math.max(0, ms / 60000L);
        long d = mins / 1440, h = (mins % 1440) / 60, m = mins % 60;
        String hm = Extras.arDigits((h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m);
        return d > 0 ? a.ar((int) d) + (Loc.en ? "d " : "ي ") + hm : hm;
    }

    /** Today's work shifts: leave and absence are on the roster but are not shifts he will work. */
    List<int[]> work(Calendar d) {
        List<int[]> out = new java.util.ArrayList<int[]>();
        for (int[] s : a.shiftsOnL("d_", MainActivity.key(d)))
            if (!MainActivity.off(s[0]) && !(s.length > 2 && ShiftStore.noWork(s[2]))) out.add(s);
        return out;
    }

    // ---------- prayer times ----------

    /** "9-12-2026" as he reads a date: «٩ ديسمبر». */
    String fetched(String dmy) {
        String[] p = dmy.split("-");
        if (p.length < 3) return dmy;
        try {
            int d = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]) - 1;
            if (m < 0 || m > 11) return dmy;
            return MainActivity.ar(d) + " " + MainActivity.MONTHS[m];
        } catch (RuntimeException e) { return dmy; }
    }

    /**
     * مواقيت الصلاة: the five times of the day the screen is showing, the next one lit, and one plain line
     * saying how fresh they are. The times are never computed on the phone: they are the ones the source gave.
     */
    View prayerCard(Calendar td) {
        LinearLayout c = a.card(0);
        LinearLayout h = new LinearLayout(a);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(a.tv(Loc.s(R.string.pray_card_title), UiKit.T_MICRO, MainActivity.MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(a.tv(Loc.s(R.string.pray_city_cairo) + " · " + Loc.s(R.string.pray_method_eg), UiKit.T_MICRO, MainActivity.MUTED, false));
        c.addView(h);
        String[] t = PrayerCache.day(a.sp, PrayerCache.key(td));
        if (t == null) {
            TextView n = a.tv(Loc.s(R.string.pray_none), UiKit.T_SMALL, MainActivity.MUTED, false);
            n.setPadding(0, dp(8), 0, dp(2));
            c.addView(n);
            return c;
        }
        // the times are Cairo wall-clock, so the one that is next is the next one in Cairo, not on the phone
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        boolean isToday = MainActivity.key(td).equals(MainActivity.key(a.today()));
        int nx = isToday ? Prayer.next(t, nowMin) : -1;
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, dp(9), 0, 0);
        for (int i = 0; i < t.length; i++) {
            final int pi = i;
            boolean on = i == nx;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(2), dp(7), dp(2), dp(7));
            // every column sits in its own soft pill, and the coming prayer is the one filled with the accent
            if (UiKit.M.flat) col.setBackground(a.box(on ? UiKit.solid(MainActivity.CYAN) : UiKit.al(0x0C, MainActivity.TXT), 0, UiKit.M.radiusSmall));
            else if (on) col.setBackground(Glass.surface(14, MainActivity.CYAN, 1f));
            // the filled chip is the one he looks for, so its label takes the ink that reads on the fill itself
            int onInk = UiKit.inkOnSolid(UiKit.solid(MainActivity.CYAN));
            TextView nm = a.tv(Loc.s(Reminder.prayerName(i)), UiKit.T_MICRO, on ? onInk : MainActivity.MUTED, true);
            nm.setGravity(Gravity.CENTER);
            nm.setMaxLines(1);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
            final String clock = "\u202A" + Extras.arDigits(t[i]) + "\u202C";
            TextView tm = a.tv(clock, UiKit.T_SMALL, on ? onInk : MainActivity.TXT, true);
            tm.setGravity(Gravity.CENTER);
            tm.setMaxLines(1);
            if (android.os.Build.VERSION.SDK_INT >= 26)
                tm.setAutoSizeTextTypeUniformWithConfiguration(8, UiKit.T_SMALL, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            col.addView(nm);
            col.addView(tm);
            col.setContentDescription(Loc.s(Reminder.prayerName(i)) + " " + clock);
            col.setOnClickListener(v -> prayerAlert(pi));
            a.pressFx(col);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
            cp.setMargins(dp(2), 0, dp(2), 0);
            row.addView(col, cp);
        }
        c.addView(row);
        String upd = a.sp.getString(PrayerCache.K_UPDATED, "");
        TextView f = a.tv(upd.length() == 0 ? Loc.s(R.string.pray_none) : Loc.f(R.string.pray_updated, fetched(upd)), UiKit.T_MICRO, MainActivity.MUTED, false);
        f.setPadding(0, dp(7), 0, 0);
        c.addView(f);
        return c;
    }

    /** One prayer's two choices: the alert at its time, and the optional half hour before it. */
    void prayerAlert(final int i) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(4), dp(2), dp(4), 0);
        final boolean[] on = {Reminder.prayOn(a.sp, i)};
        box.addView(a.switchRow(Loc.s(R.string.pray_alert_at), on, () -> {
            a.sp.edit().putBoolean("prayOn" + i, on[0]).apply();
            a.rescheduleReminders();
        }));
        final boolean[] pre = {Reminder.prayPre(a.sp, i)};
        box.addView(a.switchRow(Loc.s(R.string.pray_alert_pre), pre, () -> {
            a.sp.edit().putBoolean("prayPre" + i, pre[0]).apply();
            a.rescheduleReminders();
        }));
        new android.app.AlertDialog.Builder(a)
            .setTitle(Loc.f(R.string.pray_alert_title, Loc.s(Reminder.prayerName(i))))
            .setView(box)
            .setPositiveButton(Loc.s(R.string.s38), null)
            .show();
    }

    /** Writes the nap on that shift only; the rest of the day, and every other day, is untouched. */
    void setNap(String k, int kind, int hosp, int nap) {
        List<int[]> l = a.shiftsOnL("d_", k);
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] != kind || x[1] != hosp) continue;
            l.set(i, ShiftStore.withNap(x, nap));
            a.saveShifts(k, l);
            a.render();
            return;
        }
    }
}
