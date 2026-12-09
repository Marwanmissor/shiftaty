package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;
import java.util.List;

/** Tab 1: what matters today. Greeting, progress ring, next shifts with one-tap attendance, the coming week, warnings. */
class TodayScreen extends Screen {
    TodayScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        Calendar td = a.today(), ps = a.periodStart(), pe = a.periodEnd();
        PeriodAgg g = PeriodAgg.of(a, ps, pe, td);
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        // the header's small line: a plain greeting, the way the approved render has it (no question, no emoji)
        String greet = Loc.s(hr >= 17 ? R.string.s264 : R.string.s262);
        String title = MainActivity.ar(td.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[td.get(Calendar.MONTH)]
                + " " + MainActivity.ar(td.get(Calendar.YEAR));
        root.addView(headerRow(greet, title, Hijri.label(td), iconBtnGlyph(Glyphs.GEAR, Loc.s(R.string.k76), v -> a.openSettings())));
        root.addView(basmala(root));
        root.addView(prayerCard(td));
        root.addView(hero(g, ps, pe, td));
        root.addView(todayCard(td));
        View nap = napCard(td);
        if (nap != null) root.addView(nap);
        root.addView(nextCard(td));
        root.addView(weekStrip(td));
        View ec = a.qk.emptyCard(pe, td, g.cnt);
        if (ec != null) root.addView(ec);
        View bn = a.qk.backupNudge();
        if (bn != null) root.addView(bn);
        View fw = a.ex.fatigueCard(ps, pe);
        if (fw != null) root.addView(fw);
        a.ex.addInfoCards(root);
    }

    View hero(PeriodAgg g, Calendar ps, Calendar pe, Calendar td) {
        LinearLayout pc = a.card(0);
        pc.setBackground(Glass.surface(32, MainActivity.GREEN, 1f));
        pc.setPadding(dp(18), dp(16), dp(18), dp(16));
        TextView rg = a.tv(Loc.s(R.string.s266) + MainActivity.ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ps.get(Calendar.MONTH)] + MainActivity.arrow() + MainActivity.ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[pe.get(Calendar.MONTH)], UiKit.T_SMALL, MainActivity.MUTED, false);
        pc.addView(rg);
        List<Integer> hs = a.hids();
        if (!hs.isEmpty()) {
            LinearLayout rings = new LinearLayout(a);
            rings.setGravity(Gravity.TOP);
            for (int h : hs) {
                LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1);
                rings.addView(hospBlock(g, h, td, pe), hl);
            }
            pc.addView(rings);
        }
        if (g.absentCnt > 0 || g.leaveCnt > 0) {
            StringBuilder sb = new StringBuilder();
            if (g.leaveCnt > 0) sb.append(Loc.s(R.string.s274)).append(MainActivity.ar(g.leaveCnt));
            if (g.absentCnt > 0) { if (sb.length() > 0) sb.append("  •  "); sb.append(Loc.s(R.string.s275)).append(MainActivity.ar(g.absentCnt)); }
            TextView t = a.tv(sb.toString(), UiKit.T_SMALL, MainActivity.AMBER, true);
            t.setPadding(0, dp(10), 0, 0);
            pc.addView(t);
        }
        return pc;
    }

    /**
     * One hospital's own progress: its ring, its name, "3 من 15" and what is left. There is no combined figure
     * on this screen any more: every number here belongs to exactly one hospital. Tapping it sets its target.
     */
    View hospBlock(PeriodAgg g, int h, Calendar td, Calendar pe) {
        final int ht = a.hTarget(h);
        // every figure on this card is counted in this hospital's own shift length: the unit the target is
        // taken in on the settings page. Mixing it with 12 hour shifts made the three numbers disagree
        // (5 of 10 with 10 still to go), which is a card that cannot be true whatever the data is.
        double done = g.hd[h], planned = g.hh[h];
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(2), dp(10), dp(2), dp(2));
        int pct = ht > 0 ? (int) Math.round(100.0 * done / ht) : 0;
        Glass.Ring ring = new Glass.Ring(a, done, planned, Math.max(1, ht), false, ht > 0 ? Loc.f(R.string.k27, MainActivity.ar(pct)) : "", ht > 0 ? Loc.s(R.string.s267) : "");
        col.addView(ring, new LinearLayout.LayoutParams(dp(82), dp(82)));
        if (a.curAnim) ring.sweepIn(280);
        TextView nm = a.tv("● " + a.hospName(h), UiKit.T_MICRO, a.hospText(h), true);
        nm.setGravity(Gravity.CENTER);
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nm.setPadding(0, dp(7), 0, 0);
        col.addView(nm);
        LinearLayout big = new LinearLayout(a);
        big.setGravity(Gravity.CENTER);
        final TextView bd = a.tv(a.duNum(done), UiKit.T_DISPLAY, MainActivity.GREEN, true);
        big.addView(bd);
        // the unit word sits beside the worked figure so it is never read alone: ٥ and ٠ are a thick circle
        // and a thin oval in this font, and a bare one of them is the defect he has been reporting all night
        {
            double ds = done / 12.0;
            int dn = ds == Math.rint(ds) ? (int) ds : 11;
            TextView un = a.tv(a.duUnit(dn), UiKit.T_BODY, MainActivity.GREEN, false);
            un.setPadding(0, 0, dp(4), dp(3));
            big.addView(un);
        }
        big.addView(a.tv(ht > 0 ? Loc.s(R.string.s268) + a.shiftsCount(ht / 12.0) : "", UiKit.T_MICRO, MainActivity.TXT, false));
        col.addView(big);
        TextView st;
        double rem = ht - done;   // the line under "worked" is about the worked hours, not the plan
        if (ht <= 0) st = a.tv(Loc.s(R.string.s210), UiKit.T_MICRO, MainActivity.MUTED, false);
        else if (rem > 0) st = a.tv(Loc.s(R.string.s269) + a.shiftsCount(rem / 12.0), UiKit.T_MICRO, MainActivity.AMBER, true);
        else if (rem == 0) st = a.tv(Loc.s(R.string.s208), UiKit.T_MICRO, MainActivity.GREEN, true);
        else st = a.tv(Loc.s(R.string.overtarget) + a.shiftsCount(-rem / 12.0), UiKit.T_MICRO, MainActivity.GREEN, true);
        st.setGravity(Gravity.CENTER);
        st.setPadding(0, dp(3), 0, 0);
        col.addView(st);
        String fc = a.qk.forecast(td, pe, planned, ht);
        if (fc != null) {
            TextView ft = a.tv(fc, UiKit.T_MICRO, MainActivity.MUTED, false);
            ft.setGravity(Gravity.CENTER);
            ft.setPadding(0, dp(2), 0, 0);
            col.addView(ft);
        }
        col.setOnClickListener(v -> a.targetDialog(h));
        a.pressFx(col);
        return col;
    }

    interface Txt { String get(); }

    /** Keeps a line of text current while it is on screen (every 30 s); stops by itself when the screen is rebuilt. */
    void live(final TextView t, final Txt f) {
        t.setText(f.get());
        t.postDelayed(new Runnable() {
            @Override public void run() {
                if (!t.isAttachedToWindow()) return;
                t.setText(f.get());
                t.postDelayed(this, 30000);
            }
        }, 30000);
    }

    /** Milliseconds of `minutes` past midnight of day d (may pass 1440 for a shift that runs into the next morning). */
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

    /** Today's work shifts: leave and absence are on the roster but are not shifts he will work. */
    List<int[]> work(Calendar d) {
        List<int[]> out = new java.util.ArrayList<int[]>();
        for (int[] s : a.shiftsOnL("d_", MainActivity.key(d)))
            if (!MainActivity.off(s[0]) && !(s.length > 2 && ShiftStore.noWork(s[2]))) out.add(s);
        return out;
    }

    /** The small day line both cards open with, so the two read the same. */
    TextView dayLine(Calendar d, int days) {
        String w = days == 0 ? Loc.s(R.string.k81) : days == 1 ? Loc.s(R.string.k82)
                : MainActivity.DAYS[(d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7];
        TextView t = a.tv(w + " " + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[d.get(Calendar.MONTH)], UiKit.T_SMALL, MainActivity.MUTED, false);
        t.setPadding(0, dp(4), 0, 0);
        return t;
    }

    TextView shiftName(int[] s) {
        TextView t = a.tv(MainActivity.KIND_NAME[s[0]] + "  ·  " + a.hospName(s[1]), UiKit.T_DISPLAY, a.hospText(s[1]), true);
        t.setPadding(0, dp(8), 0, 0);
        return t;
    }

    /** The shift the today card is showing, so the next card never repeats it. */
    private long shownStart;

    /** شيفتك النهاردة: today's own shift and where it stands right now (running, coming, finished, or a day off). */
    View todayCard(Calendar td) {
        shownStart = 0;
        final long now = System.currentTimeMillis();
        LinearLayout c = a.card(0);
        c.addView(a.tv(Loc.s(R.string.tc_today), UiKit.T_SMALL, MainActivity.MUTED, true));
        c.addView(dayLine(td, 0));

        int[] cur = null, soon = null, past = null;
        long cs = 0, ce = 0, ss = 0, pe = 0;
        Calendar y = (Calendar) td.clone(); y.add(Calendar.DAY_OF_MONTH, -1);
        for (int[] s : work(y)) {           // last night's shift, when it runs into this morning
            long st = at(y, ShiftStore.START_MIN[s[0]]), en = at(y, ShiftStore.END_MIN[s[0]]);
            if (st <= now && now < en) { cur = s; cs = st; ce = en; }
        }
        for (int[] s : work(td)) {
            long st = at(td, ShiftStore.START_MIN[s[0]]), en = at(td, ShiftStore.END_MIN[s[0]]);
            if (st <= now && now < en) { if (cur == null || st > cs) { cur = s; cs = st; ce = en; } }
            else if (st > now) { if (soon == null || st < ss) { soon = s; ss = st; } }
            else if (en <= now) { if (past == null || en > pe) { past = s; pe = en; } }
        }

        if (cur != null) {
            shownStart = cs;
            c.addView(shiftName(cur));
            c.addView(a.tv(range(cur[0]), UiKit.T_SMALL, MainActivity.MUTED, false));
            long total = Math.max(1, (ce - cs) / 60000L), done = Math.max(0, Math.min(total, (now - cs) / 60000L));
            c.addView(a.bar(done, done, (int) total));
            final long en = ce;
            TextView st = a.tv("", UiKit.T_BODY, MainActivity.GREEN, true);
            live(st, () -> Loc.f(R.string.now_ends, left(Math.max(60000L, en - System.currentTimeMillis()))));
            c.addView(st);
        } else if (soon != null) {
            shownStart = ss;
            c.addView(shiftName(soon));
            c.addView(a.tv(range(soon[0]), UiKit.T_SMALL, MainActivity.MUTED, false));
            final long start = ss;
            TextView st = a.tv("", UiKit.T_BODY, MainActivity.CYAN, true);
            live(st, () -> Loc.f(R.string.tc_in, left(Math.max(60000L, start - System.currentTimeMillis()))));
            c.addView(st);
        } else if (past != null) {
            c.addView(shiftName(past));
            c.addView(a.tv(range(past[0]), UiKit.T_SMALL, MainActivity.MUTED, false));
            c.addView(a.tv(Loc.s(R.string.tc_ended), UiKit.T_BODY, MainActivity.MUTED, true));
        } else {
            TextView off = a.tv(Loc.s(R.string.tc_off), UiKit.T_DISPLAY, MainActivity.TXT, true);
            off.setPadding(0, dp(8), 0, 0);
            c.addView(off);
            c.addView(a.tv(Loc.s(R.string.tc_rest), UiKit.T_BODY, MainActivity.MUTED, false));
        }
        a.qk.attendance(c, td);
        return c;
    }

    /** شيفتك الجاي: the next shift still to come, in the same shape as today's card. */
    View nextCard(Calendar td) {
        final long now = System.currentTimeMillis();
        LinearLayout c = a.card(0);
        c.addView(a.tv(Loc.s(R.string.tc_next), UiKit.T_SMALL, MainActivity.MUTED, true));
        Calendar d = (Calendar) td.clone();
        boolean found = false;
        for (int i = 0; i < 40 && !found; i++, d.add(Calendar.DAY_OF_MONTH, 1)) {
            long best = Long.MAX_VALUE; int[] bs = null;
            for (int[] s : work(d)) {
                long st = at(d, ShiftStore.START_MIN[s[0]]);
                if (st == shownStart) continue;   // already on the card above
                if (st > now && st < best) { best = st; bs = s; }
            }
            if (bs == null) continue;
            found = true;
            c.addView(dayLine(d, i));
            c.addView(shiftName(bs));
            c.addView(a.tv(range(bs[0]), UiKit.T_SMALL, MainActivity.MUTED, false));
            final long start = best;
            TextView st = a.tv("", UiKit.T_BODY, MainActivity.CYAN, true);
            live(st, () -> Loc.f(R.string.tc_in, left(Math.max(60000L, start - System.currentTimeMillis()))));
            c.addView(st);
        }
        if (!found) {
            TextView t = a.tv(Loc.s(R.string.tc_none), UiKit.T_BODY, MainActivity.MUTED, false);
            t.setPadding(0, dp(8), 0, 0);
            c.addView(t);
        }
        return c;
    }

    /** Seven glass capsules for the next seven days. */
    View weekStrip(Calendar td) {
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(sectionLabel(Loc.s(R.string.s279)));
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, dp(6), 0, 0);
        for (int i = 0; i < 7; i++) {
            final Calendar d = (Calendar) td.clone(); d.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> l = a.shiftsOn(MainActivity.key(d));
            int wd = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            LinearLayout c = new LinearLayout(a);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER);
            c.setPadding(0, dp(10), 0, dp(10));
            c.setBackground(i == 0 ? Glass.surface(20, MainActivity.CYAN, 1f) : Glass.faint(20));
            TextView dn = a.tv(MainActivity.DAYS_SHORT[wd], UiKit.T_SMALL, i == 0 ? MainActivity.txtOn(MainActivity.CYAN) : MainActivity.MUTED, true);
            TextView num = a.tv(MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)), UiKit.T_TITLE, MainActivity.TXT, true);
            dn.setGravity(Gravity.CENTER); num.setGravity(Gravity.CENTER);
            c.addView(dn); c.addView(num);
            View mark;
            if (l.isEmpty()) { TextView e = a.tv("–", UiKit.T_SMALL, MainActivity.MUTED, false); e.setGravity(Gravity.CENTER); mark = e; }
            else {
                int[] s = l.get(0);
                TextView m = a.tv(MainActivity.KIND_NAME[s[0]] + (l.size() > 1 ? "+" : ""), UiKit.T_MICRO, a.inkOf(s), true);
                m.setGravity(Gravity.CENTER); m.setPadding(dp(1), dp(2), dp(1), dp(2));
                m.setSingleLine(true);
                if (android.os.Build.VERSION.SDK_INT >= 26)
                    m.setAutoSizeTextTypeUniformWithConfiguration(7, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
                m.setBackground(Glass.accent(8, a.fillOf(s)));
                mark = m;
            }
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2); mp.setMargins(dp(5), dp(6), dp(5), 0);
            c.addView(mark, mp);
            c.setOnClickListener(v -> a.dayDialog(d));
            c.setContentDescription(MainActivity.DAYS[wd] + " " + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)) + (l.isEmpty() ? Loc.s(R.string.s16) : Loc.s(R.string.s17) + a.shiftLabel(l.get(0)).replace(" ● ", " - ")));
            a.pressFx(c);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(88), 1); cp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(c, cp);
            if (a.curAnim) Glass.pop(c, 380 + i * 55);
        }
        wrap.addView(row);
        return wrap;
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
        h.addView(a.tv(Loc.s(R.string.pray_card_title), UiKit.T_SMALL, MainActivity.MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(a.tv(Loc.s(R.string.pray_city_cairo) + " · " + Loc.s(R.string.pray_method_eg), UiKit.T_MICRO, MainActivity.MUTED, false));
        c.addView(h);
        String[] t = PrayerCache.day(a.sp, PrayerCache.key(td));
        if (t == null) {
            TextView n = a.tv(Loc.s(R.string.pray_none), UiKit.T_SMALL, MainActivity.MUTED, false);
            n.setPadding(0, dp(8), 0, dp(2));
            c.addView(n);
            return c;
        }
        Calendar now = Calendar.getInstance();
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
            col.setPadding(dp(1), dp(7), dp(1), dp(7));
            if (on) col.setBackground(Glass.surface(14, MainActivity.CYAN, 1f));
            TextView nm = a.tv(Loc.s(Reminder.prayerName(i)), UiKit.T_MICRO, on ? MainActivity.txtOn(MainActivity.CYAN) : MainActivity.MUTED, true);
            nm.setGravity(Gravity.CENTER);
            nm.setSingleLine(true);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
            final String clock = Loc.en ? Prayer.fmt12(t[i], false) : Extras.arDigits(Prayer.fmt12(t[i], true));
            TextView tm = a.tv(clock, UiKit.T_BODY, MainActivity.TXT, true);
            tm.setGravity(Gravity.CENTER);
            tm.setSingleLine(true);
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

    // ---------- the nap ----------

    /**
     * التشفت: the three hour window inside a night shift, chosen for that one shift. Only a shift that runs into
     * the night has one, and the card is not drawn at all on a day shift, so the option never appears where it
     * cannot apply.
     */
    View napCard(Calendar td) {
        Calendar d = null;
        int[] s = null;
        for (int[] x : a.shiftsOnL("d_", MainActivity.key(td)))
            if (ShiftStore.napAllowed(x[0]) && !(x.length > 2 && ShiftStore.noWork(x[2]))) { d = td; s = x; break; }
        if (s == null) {                      // last night's shift, when it is still running into this morning
            Calendar y = (Calendar) td.clone();
            y.add(Calendar.DAY_OF_MONTH, -1);
            for (int[] x : a.shiftsOnL("d_", MainActivity.key(y)))
                if (ShiftStore.napAllowed(x[0]) && !(x.length > 2 && ShiftStore.noWork(x[2]))) { d = y; s = x; break; }
        }
        if (s == null) return null;
        final String k = MainActivity.key(d);
        final int kind = s[0], hosp = s[1], cur = ShiftStore.napOf(s);
        LinearLayout c = a.card(0);
        LinearLayout h = new LinearLayout(a);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(a.tv(Loc.s(R.string.nap_card_title), UiKit.T_SMALL, MainActivity.MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(a.tv(MainActivity.KIND_NAME[kind] + " · " + a.hospName(hosp), UiKit.T_MICRO, a.hospText(hosp), true));
        c.addView(h);
        Glass.Segment seg = new Glass.Segment(a,
                new String[]{Loc.s(R.string.nap_none), Loc.s(R.string.nap_window_1), Loc.s(R.string.nap_window_2)},
                new int[]{MainActivity.MUTED, MainActivity.MAG, MainActivity.MAG},
                cur < 0 ? 0 : cur + 1, i -> setNap(k, kind, hosp, i - 1));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(30));
        slp.topMargin = dp(10);
        c.addView(seg, slp);
        String tot = Loc.f(R.string.nap_total, a.numLoc(MainActivity.KIND_HOURS[kind]), a.numLoc(cur < 0 ? 0 : ShiftStore.NAP_HOURS));
        TextView tl = a.tv(tot, UiKit.T_SMALL, cur < 0 ? MainActivity.MUTED : MainActivity.MAG, true);
        tl.setPadding(0, dp(8), 0, 0);
        c.addView(tl);
        TextView note = a.tv(Loc.s(R.string.nap_note), UiKit.T_MICRO, MainActivity.MUTED, false);
        note.setPadding(0, dp(3), 0, 0);
        c.addView(note);
        return c;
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
