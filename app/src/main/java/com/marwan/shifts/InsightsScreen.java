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

    @Override void build(LinearLayout root) {
        Calendar td = a.today(), ps = a.periodStart(), pe = a.periodEnd();
        PeriodAgg g = PeriodAgg.of(a, ps, pe, td);
        Extras.St s = a.ex.stats();
        int tg = a.target();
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

        // hours per week, bars grow in
        LinearLayout wc = a.card(0);
        wc.addView(a.tv(Loc.s(R.string.s201), 13, MainActivity.MUTED, true));
        double[] wv = new double[g.weeks];
        String[] wl = new String[g.weeks];
        for (int i = 0; i < g.weeks; i++) { wv[i] = g.week[i]; wl[i] =Loc.f(R.string.k65, MainActivity.ar(i + 1)); }
        Glass.Bars bars = new Glass.Bars(a, wv, wl, MainActivity.CYAN);
        wc.addView(bars, lp(-1, dp(150), 8));
        if (a.curAnim) bars.growIn(250);
        root.addView(wc);

        // headline numbers
        LinearLayout hc = a.card(0);
        LinearLayout big = new LinearLayout(a);
        big.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout l1 = new LinearLayout(a); l1.setOrientation(LinearLayout.VERTICAL);
        l1.addView(a.tv(Loc.s(R.string.s202), 12, MainActivity.MUTED, false));
        final TextView n1 = a.tv(a.duNum(g.done), 34, MainActivity.GREEN, true);
        l1.addView(n1);
        if (a.curAnim) Glass.countUp(n1, g.done, 200, v -> a.duNum(Math.floor(v * 2) / 2.0));
        LinearLayout l2 = new LinearLayout(a); l2.setOrientation(LinearLayout.VERTICAL);
        l2.addView(a.tv(Loc.s(R.string.s203), 12, MainActivity.MUTED, false));
        l2.addView(a.tv(a.duNum(g.planned), 34, MainActivity.TXT, true));
        LinearLayout l3 = new LinearLayout(a); l3.setOrientation(LinearLayout.VERTICAL);
        l3.addView(a.tv(Loc.s(R.string.s204), 12, MainActivity.MUTED, false));
        l3.addView(a.tv(a.duNum(tg), 34, MainActivity.AMBER, true));
        big.addView(l1, new LinearLayout.LayoutParams(0, -2, 1));
        big.addView(l2, new LinearLayout.LayoutParams(0, -2, 1));
        big.addView(l3, new LinearLayout.LayoutParams(0, -2, 1));
        hc.addView(big);
        hc.addView(a.bar(g.done, g.planned, tg));
        root.addView(hc);

        // shift types, weekend, streak ...
        LinearLayout sc = a.card(0);
        sc.addView(a.tv(Loc.s(R.string.s205), 13, MainActivity.MUTED, true));
        a.ex.statsInto(sc, s);
        root.addView(sc);

        // per hospital targets
        List<Integer> hs0 = a.hids();
        LinearLayout hl = a.card(0);
        hl.addView(a.tv(Loc.s(R.string.s206), 13, MainActivity.MUTED, true));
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
