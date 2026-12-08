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
        String greet = hr < 5 ? Loc.s(R.string.s261) : hr < 12 ? Loc.s(R.string.s262) : hr < 17 ? Loc.s(R.string.s263) : hr < 21 ? Loc.s(R.string.s264) : Loc.s(R.string.s265);
        int wd = (td.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        String title = MainActivity.DAYS[wd] + " " + MainActivity.ar(td.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[td.get(Calendar.MONTH)];
        root.addView(header(greet, title, iconBtn("⚙",Loc.s(R.string.k76), v -> a.settingsDialog())));
        root.addView(hero(g, ps, pe, td));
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

    /** Remembers whether the breakdown under the ring is open, so it survives a re-render. */
    static boolean heroOpen = false;

    View hero(PeriodAgg g, Calendar ps, Calendar pe, Calendar td) {
        int tg = a.target();
        double shown = g.done;
        LinearLayout pc = a.card(0);
        pc.setBackground(Glass.surface(32, MainActivity.GREEN, 1f));
        pc.setPadding(dp(18), dp(16), dp(18), dp(16));
        TextView rg = a.tv(Loc.s(R.string.s266) + MainActivity.ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ps.get(Calendar.MONTH)] + MainActivity.arrow() + MainActivity.ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[pe.get(Calendar.MONTH)], 12, MainActivity.MUTED, false);
        pc.addView(rg);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, 0);
        int pct = (int) Math.round(100.0 * shown / Math.max(1, tg));
        Glass.Ring ring = new Glass.Ring(a, g.done, g.planned, tg, false,Loc.f(R.string.k27, MainActivity.ar(pct)), Loc.s(R.string.s267));
        row.addView(ring, new LinearLayout.LayoutParams(dp(124), dp(124)));
        if (a.curAnim) ring.sweepIn(280);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), 0, 0, 0);
        col.addView(a.tv(Loc.s(R.string.s202), 12, MainActivity.MUTED, false));
        LinearLayout big = new LinearLayout(a);
        big.setGravity(Gravity.BOTTOM);
        final TextView bd = a.tv(a.duNum(shown), 40, MainActivity.GREEN, true);
        big.addView(bd);
        if (a.curAnim) Glass.countUp(bd, shown, 280, v -> a.duNum(Math.floor(v * 2) / 2.0));
        big.addView(a.tv(" " + a.duUnit(), 14, MainActivity.TXT, false));
        big.addView(a.tv("   " + Loc.s(R.string.s268) + a.du(tg), 14, MainActivity.TXT, false));
        col.addView(big);
        double rem = tg - g.done;   // the line under "worked" is about the worked hours, not the plan
        TextView st;
        if (rem > 0) st = a.tv(Loc.s(R.string.s269) + a.du(rem), 13, MainActivity.AMBER, true);
        else if (rem == 0) st = a.tv(Loc.s(R.string.s208), 13, MainActivity.GREEN, true);
        else st = a.tv(Loc.s(R.string.overtarget) + a.du(-rem), 13, MainActivity.GREEN, true);
        st.setPadding(0, dp(4), 0, 0);
        col.addView(st);
        String fc = a.qk.forecast(td, pe, g.planned, tg);
        if (fc != null) { TextView ft = a.tv(fc, 12, MainActivity.MUTED, false); ft.setPadding(0, dp(3), 0, 0); col.addView(ft); }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        pc.addView(row);

        // tap the numbers to unfold the breakdown of the same period, no screen change
        final LinearLayout detail = new LinearLayout(a);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setPadding(0, dp(12), 0, 0);
        for (int h : a.hids()) {
            LinearLayout hr = new LinearLayout(a);
            hr.setGravity(Gravity.CENTER_VERTICAL);
            hr.setPadding(0, dp(4), 0, 0);
            TextView nm = a.tv("● " + a.hospName(h), 13, a.hospText(h), true);
            hr.addView(nm, new LinearLayout.LayoutParams(0, -2, 1));
            int ht = a.hTarget(h);
            String line = ht > 0 ? a.duNum(g.hh[h]) + " / " + a.du(ht) : a.du(g.hh[h]);
            hr.addView(a.tv(line, 13, MainActivity.TXT, true));
            detail.addView(hr);
            if (ht > 0) detail.addView(a.bar(g.hd[h], g.hh[h], ht));   // worked so far / planned / target
        }
        if (g.absentCnt > 0 || g.leaveCnt > 0) {
            StringBuilder sb = new StringBuilder();
            if (g.leaveCnt > 0) sb.append(Loc.s(R.string.s274)).append(MainActivity.ar(g.leaveCnt));
            if (g.absentCnt > 0) { if (sb.length() > 0) sb.append("  •  "); sb.append(Loc.s(R.string.s275)).append(MainActivity.ar(g.absentCnt)); }
            detail.addView(a.tv(sb.toString(), 12, MainActivity.AMBER, true));
        }
        detail.setVisibility(View.VISIBLE);
        pc.addView(detail);

        LinearLayout chips = new LinearLayout(a);
        chips.setPadding(0, dp(14), 0, 0);
        String[][] cd = {{Loc.s(R.string.k77), a.du(g.planned)}, {Loc.s(R.string.target_label), a.du(tg)}, {Loc.s(R.string.k80), a.du(Math.max(0, tg - g.done))}};
        for (String[] x : cd) {
            LinearLayout b = new LinearLayout(a); b.setOrientation(LinearLayout.VERTICAL); b.setGravity(Gravity.CENTER);
            b.setBackground(Glass.faint(16)); b.setPadding(dp(4), dp(9), dp(4), dp(9));
            TextView v1 = a.tv(x[1], 16, MainActivity.TXT, true); v1.setGravity(Gravity.CENTER);
            TextView l2 = a.tv(x[0], 11, MainActivity.MUTED, false); l2.setGravity(Gravity.CENTER);
            b.addView(v1); b.addView(l2);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1); cl.setMargins(dp(3), 0, dp(3), 0);
            chips.addView(b, cl);
        }
        pc.addView(chips);

        return pc;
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
        long h = mins / 60, m = mins % 60;
        return (h > 0 ? a.ar((int) h) + Loc.s(R.string.cd_h) : "") + (m > 0 ? (h > 0 ? " " : "") + a.ar((int) m) + Loc.s(R.string.cd_m) : "");
    }

    /** The shift running right now (with how long is left), or else the next one that has not started. Null when none in 8 days. */
    View countdown() {
        final long now = System.currentTimeMillis();
        // a shift that is on right now, including last night's one that runs into this morning
        for (int back = 1; back >= 0; back--) {
            Calendar d = a.today(); d.add(Calendar.DAY_OF_MONTH, -back);
            for (int[] s : a.shiftsOnL("d_", MainActivity.key(d))) {
                if (MainActivity.off(s[0]) || (s.length > 2 && ShiftStore.noWork(s[2]))) continue;
                long st = at(d, ShiftStore.START_MIN[s[0]]), en = at(d, ShiftStore.END_MIN[s[0]]);
                if (st <= now && now < en) return runningBlock(s, st, en);
            }
        }
        Calendar d = a.today();
        for (int i = 0; i < 8; i++, d.add(Calendar.DAY_OF_MONTH, 1)) {
            long best = Long.MAX_VALUE; int[] bs = null;
            for (int[] s : a.shiftsOnL("d_", MainActivity.key(d))) {
                if (MainActivity.off(s[0]) || (s.length > 2 && ShiftStore.noWork(s[2]))) continue;   // leave or absence: not worked
                long t = at(d, ShiftStore.START_MIN[s[0]]);
                if (t > now && t < best) { best = t; bs = s; }
            }
            if (bs != null) return nextBlock(bs, best);
        }
        return null;
    }

    View runningBlock(int[] s, final long st, final long en) {
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(0, dp(8), 0, dp(2));
        b.addView(a.tv("● " + Loc.s(R.string.now_title), 12, MainActivity.GREEN, true));
        TextView ti = a.tv(MainActivity.KIND_NAME[s[0]] + "  ·  " + a.hospName(s[1]), 20, a.hospText(s[1]), true);
        ti.setPadding(0, dp(4), 0, 0);
        b.addView(ti);
        b.addView(a.tv(range(s[0]), 12, MainActivity.MUTED, false));
        long total = Math.max(1, (en - st) / 60000L), done = Math.max(0, Math.min(total, (System.currentTimeMillis() - st) / 60000L));
        b.addView(a.bar(done, done, (int) total));
        TextView ends = a.tv("", 14, MainActivity.GREEN, true);
        live(ends, () -> Loc.f(R.string.now_ends, left(Math.max(60000L, en - System.currentTimeMillis()))));
        b.addView(ends);
        return b;
    }

    View nextBlock(int[] s, final long start) {
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(0, dp(8), 0, dp(2));
        TextView t = a.tv("", 20, MainActivity.CYAN, true);
        live(t, () -> Loc.f(R.string.cd_fmt, left(Math.max(60000L, start - System.currentTimeMillis()))));
        b.addView(t);
        TextView w = a.tv(MainActivity.KIND_NAME[s[0]] + "  ·  " + a.hospName(s[1]), 14, a.hospText(s[1]), true);
        w.setPadding(0, dp(3), 0, 0);
        b.addView(w);
        b.addView(a.tv(range(s[0]), 12, MainActivity.MUTED, false));
        return b;
    }

    View nextCard(Calendar td) {
        LinearLayout nc = a.card(0);
        nc.addView(a.tv(Loc.s(R.string.s278), 13, MainActivity.MUTED, true));
        View cdn = countdown();
        if (cdn != null) nc.addView(cdn);
        String[] lbl = {Loc.s(R.string.k81),Loc.s(R.string.k82)};
        for (int i = 0; i < 2; i++) {
            Calendar d = (Calendar) td.clone(); d.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> l = a.shiftsOnL("d_", MainActivity.key(d));
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(i == 0 ? 10 : 12), 0, 0);
            TextView dl = a.tv(lbl[i], 15, MainActivity.TXT, true);
            row.addView(dl, new LinearLayout.LayoutParams(dp(76), -2));
            if (l.isEmpty()) row.addView(a.tv(Loc.s(R.string.s13), 15, MainActivity.MUTED, false));
            else {
                LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                for (int[] s : l) { LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.bottomMargin = dp(4); col.addView(badge(s, true), bp); }
                row.addView(col);
            }
            nc.addView(row);
            if (i == 0) a.qk.attendance(nc, d);
        }
        Calendar nx0 = (Calendar) td.clone(); nx0.add(Calendar.DAY_OF_MONTH, 2);
        for (int q = 0; q < 40; q++, nx0.add(Calendar.DAY_OF_MONTH, 1)) {
            List<int[]> ql = a.shiftsOnL("d_", MainActivity.key(nx0));
            boolean wk = false;
            for (int[] x : ql) if (!MainActivity.off(x[0]) && !(x.length > 2 && ShiftStore.noWork(x[2]))) wk = true;
            if (wk) {
                int wdn = (nx0.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
                StringBuilder sb2 = new StringBuilder();
                for (int[] x : ql) { if (sb2.length() > 0) sb2.append(" + "); sb2.append(a.shiftLabel(x)); }
                TextView nt = a.tv(Loc.s(R.string.s260) + MainActivity.DAYS[wdn] + " " + MainActivity.ar(nx0.get(Calendar.DAY_OF_MONTH)) + " — " + sb2, 13, MainActivity.MUTED, false);
                nt.setPadding(0, dp(6), 0, 0);
                nc.addView(nt);
                break;
            }
        }
        return nc;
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
            TextView dn = a.tv(MainActivity.DAYS_SHORT[wd], 12, i == 0 ? MainActivity.txtOn(MainActivity.CYAN) : MainActivity.MUTED, true);
            TextView num = a.tv(MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)), 17, MainActivity.TXT, true);
            dn.setGravity(Gravity.CENTER); num.setGravity(Gravity.CENTER);
            c.addView(dn); c.addView(num);
            View mark;
            if (l.isEmpty()) { TextView e = a.tv("–", 12, MainActivity.MUTED, false); e.setGravity(Gravity.CENTER); mark = e; }
            else {
                int[] s = l.get(0);
                TextView m = a.tv(MainActivity.KIND_NAME[s[0]] + (l.size() > 1 ? "+" : ""), 11, a.inkOf(s), true);
                m.setGravity(Gravity.CENTER); m.setPadding(dp(2), dp(2), dp(2), dp(2));
                m.setBackground(Glass.accent(8, a.fillOf(s)));
                mark = m;
            }
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2); mp.setMargins(dp(5), dp(6), dp(5), 0);
            c.addView(mark, mp);
            c.setOnClickListener(v -> a.dayDialog(d));
            c.setContentDescription(MainActivity.DAYS[wd] + " " + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)) + (l.isEmpty() ? Loc.s(R.string.s16) : Loc.s(R.string.s17) + a.shiftLabel(l.get(0)).replace(" ● ", " - ")));
            a.pressFx(c);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1); cp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(c, cp);
            if (a.curAnim) Glass.pop(c, 380 + i * 55);
        }
        wrap.addView(row);
        return wrap;
    }
}
