package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;
import java.util.List;

/** Tab 3: numbers for the period you are looking at (actual roster only). */
class InsightsScreen extends Screen {
    InsightsScreen(MainActivity a) { super(a); }

    /** A pale card with a small label, one big figure and a line under it: the sheet's unit for a single fact. */
    View figCard(String label, String figure, String sub, int figureInk) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(UiKit.M.flat ? a.box(MainActivity.DEEP, MainActivity.LINE, UiKit.M.radius)
                                     : Glass.surface(UiKit.M.radius, MainActivity.CYAN, 0.45f));
        c.setPadding(dp(12), dp(11), dp(12), dp(12));
        c.addView(a.label(label));
        TextView f = a.tv(figure, UiKit.T_TITLE, figureInk, true);
        f.setPadding(0, dp(6), 0, 0);
        c.addView(f);
        TextView s2 = a.tv(sub, UiKit.T_MICRO, MainActivity.MUTED, false);
        s2.setPadding(0, dp(3), 0, 0);
        c.addView(s2);
        return c;
    }

    /** Hours with the word agreeing with the count: «٣ ساعات», «٢٧٫٥ ساعة». */
    String hoursWord(double h) {
        int n = Math.abs(h - Math.rint(h)) < 0.001 ? (int) Math.rint(h) : 11;
        return a.hrs(h) + " " + Loc.plural(n, R.string.unit_hour_1, R.string.unit_hour_2,
                R.string.unit_hour_few, R.string.unit_hour_many);
    }

    /**
     * Average hours between one shift ending and the next starting, over the period, and the sleep the shift itself
     * carries. A gap is measured on worked days only: an off day in between is still rest, so it counts in full.
     */
    double[] restFatigue(Calendar ps, Calendar pe, Calendar td) {
        double gapSum = 0, nap = 0;
        int gaps = 0;
        long prevEnd = Long.MIN_VALUE;
        Calendar c = (Calendar) ps.clone();
        while (!c.after(pe)) {
            String k = MainActivity.key(c);
            for (int[] x : a.shiftsOnL("d_", k)) {
                if (ShiftStore.off(x[0])) continue;
                if (ShiftStore.napOf(x) >= 0) nap += ShiftStore.NAP_HOURS;
                long st = TodayScreen.at(c, ShiftStore.START_MIN[x[0]]);
                long en = TodayScreen.at(c, ShiftStore.END_MIN[x[0]]);
                if (en <= st) en += 24 * 60 * 60 * 1000L;             // a night shift ends the next morning
                if (prevEnd != Long.MIN_VALUE && st > prevEnd) { gapSum += (st - prevEnd) / 3600000.0; gaps++; }
                if (en > prevEnd) prevEnd = en;
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return new double[]{gaps > 0 ? gapSum / gaps : 0, nap};
    }

    @Override void build(LinearLayout root) {
        Calendar td = a.today(), ps = a.periodStart(), pe = a.periodEnd();
        PeriodAgg g = PeriodAgg.of(a, ps, pe, td);
        Extras.St s = a.ex.stats();
        root.addView(header(Loc.s(R.string.s3), Loc.s(R.string.s199)));
        root.addView(periodNav(ps, pe), lp(-1, -2, 10));

        if (g.cnt == 0) {
            LinearLayout e = a.card(0);
            e.setGravity(Gravity.CENTER);
            e.setPadding(dp(16), dp(30), dp(16), dp(30));
            TextView em = a.tv("📭", 40, MainActivity.TXT, false); em.setGravity(Gravity.CENTER);
            TextView et = a.tv(Loc.s(R.string.s200), 15, MainActivity.MUTED, true); et.setGravity(Gravity.CENTER); et.setPadding(0, dp(8), 0, 0);
            e.addView(em); e.addView(et);
            root.addView(e);
            return;
        }

        // the sheet's own three above the detail: this month against the last, the leave that counts toward the
        // target, and the rest between shifts with its state
        Extras.St pv = a.ex.stats(-1);
        double dH = g.planned - pv.planned;
        LinearLayout two = new LinearLayout(a);
        LinearLayout.LayoutParams twoLp = new LinearLayout.LayoutParams(-1, -2);
        twoLp.topMargin = dp(10);
        two.setLayoutParams(twoLp);
        // with no last month to compare against, the card states the month itself rather than a delta from nothing
        two.addView(figCard(Loc.s(R.string.stat_mom),
                pv.planned > 0 ? (dH >= 0 ? "+" : "−") + a.du(Math.abs(dH)) : a.du(g.planned),
                pv.planned > 0 ? Loc.f(R.string.stat_vs, a.du(g.planned), a.du(pv.planned)) : Loc.s(R.string.k20s),
                pv.planned > 0 && dH < 0 ? MainActivity.MUTED : MainActivity.GREEN), a.weight());
        LinearLayout.LayoutParams figLp = new LinearLayout.LayoutParams(0, -2, 1);
        figLp.setMarginStart(dp(8));
        two.addView(figCard(Loc.s(R.string.stat_leave),
                MainActivity.ar(g.leaveCnt),
                Loc.s(R.string.stat_in_target), MainActivity.TXT), figLp);
        root.addView(two);

        double[] rf = restFatigue(ps, pe, td);
        LinearLayout rc = a.card(0);
        LinearLayout rh = new LinearLayout(a);
        rh.setGravity(Gravity.CENTER_VERTICAL);
        rh.addView(a.label(Loc.s(R.string.stat_rest)), new LinearLayout.LayoutParams(0, -2, 1));
        boolean ok = rf[0] >= 12;
        rh.addView(a.chip(Loc.s(ok ? R.string.stat_balanced : R.string.stat_tight),
                UiKit.al(0x1E, ok ? MainActivity.GREEN : MainActivity.AMBER),
                ok ? MainActivity.GREEN : MainActivity.AMBER, true));
        rc.addView(rh);
        TextView rl = a.tv(Loc.f(R.string.stat_rest_avg, hoursWord(rf[0])), UiKit.T_SMALL, MainActivity.TXT, true);
        rl.setPadding(0, dp(7), 0, 0);
        rc.addView(rl);
        if (rf[1] > 0) {
            TextView rn = a.tv(Loc.f(R.string.stat_rest_note, hoursWord(rf[1])), UiKit.T_MICRO, MainActivity.MUTED, false);
            rn.setPadding(0, dp(4), 0, 0);
            rc.addView(rn);
        }
        root.addView(rc);

        // hours per week, bars grow in
        LinearLayout wc = a.card(0);
        wc.addView(a.label(Loc.s(R.string.s201)));
        double[] wv = new double[g.weeks];
        String[] wl = new String[g.weeks];
        for (int i = 0; i < g.weeks; i++) { wv[i] = g.week[i]; wl[i] =Loc.f(R.string.k65, MainActivity.ar(i + 1)); }
        Glass.Bars bars = new Glass.Bars(a, wv, wl, MainActivity.CYAN);
        wc.addView(bars, lp(-1, dp(150), 8));
        if (a.curAnim) bars.growIn(250);
        root.addView(wc);

        // shift types, weekend, streak ...
        LinearLayout sc = a.card(0);
        sc.addView(a.label(Loc.s(R.string.s205)));
        a.ex.statsInto(sc, s);
        root.addView(sc);

        // per hospital targets
        List<Integer> hs0 = a.hids();
        LinearLayout hl = a.card(0);
        hl.addView(a.label(Loc.s(R.string.s206)));
        for (int q = 0; q < hs0.size(); q++) {
            final int i = hs0.get(q);
            LinearLayout h = new LinearLayout(a);
            h.setOrientation(LinearLayout.VERTICAL);
            h.setBackground(Glass.surface(18, a.hospColor(i), 0.4f));
            h.setPadding(dp(14), dp(10), dp(14), dp(10));
            h.addView(a.tv(a.hospName(i), 13, a.hospText(i), true));
            int ht = a.hTarget(i);
            h.addView(a.tv(a.du(g.hh[i]) + (ht > 0 ? " / " + a.du(ht) : ""), 19, MainActivity.TXT, true));
            if (ht > 0) {
                h.addView(a.bar(g.hd[i], g.hh[i], ht));
                double r2 = ht - g.hh[i];
                if (r2 > 0) h.addView(a.tv(Loc.s(R.string.s207) + a.du(r2), 12, MainActivity.AMBER, true));
                else if (r2 == 0) h.addView(a.tv(Loc.s(R.string.s208), 12, MainActivity.GREEN, true));
                else h.addView(a.tv(Loc.s(R.string.s209) + a.du(-r2), 12, MainActivity.GREEN, true));
            } else h.addView(a.tv(Loc.s(R.string.s210), 12, MainActivity.MUTED, false));
            h.addView(a.tv(a.du(g.hh[i]) + Loc.s(R.string.worked_sep) + a.du(g.hd[i]), 12, MainActivity.MUTED, false));
            h.setOnClickListener(v -> a.targetDialog(i));
            a.pressFx(h);
            hl.addView(h, lp(-1, -2, 10));
        }
        root.addView(hl);

        // attendance log
        LinearLayout lc = a.card(0);
        lc.addView(a.tv(Loc.s(R.string.s212), 13, MainActivity.MUTED, true));
        for (int rowI = 0; rowI < 2; rowI++) {
            LinearLayout lr = new LinearLayout(a);
            lr.setPadding(0, dp(rowI == 0 ? 10 : 6), 0, 0);
            for (int q = rowI * 3; q < Math.min(MainActivity.ST_NAME.length, rowI * 3 + 3); q++) {
                LinearLayout b = new LinearLayout(a); b.setOrientation(LinearLayout.VERTICAL); b.setGravity(Gravity.CENTER);
                b.setBackground(Glass.surface(16, MainActivity.ST_COL[q], 0.3f)); b.setPadding(dp(2), dp(9), dp(2), dp(9));
                TextView n = a.tv(MainActivity.ar(g.stc[q]), 22, MainActivity.ST_COL[q], true); n.setGravity(Gravity.CENTER);
                TextView l = a.tv(MainActivity.ST_NAME[q], 11, MainActivity.MUTED, false); l.setGravity(Gravity.CENTER);
                b.addView(n); b.addView(l);
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1); cl.setMargins(dp(3), 0, dp(3), 0);
                lr.addView(b, cl);
            }
            lc.addView(lr);
        }
        for (int q = 0; q < g.ded.size() && q < 6; q++) {
            TextView dn = a.tv("✕ " + g.ded.get(q), 12, 0xFFFF5470, false);
            dn.setPadding(0, dp(6), 0, 0);
            lc.addView(dn);
        }
        root.addView(lc);
        a.ex.addInfoCards(root);
    }
}
