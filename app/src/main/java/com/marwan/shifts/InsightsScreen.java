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

    /** A figure with its sign, or a range, kept in reading order inside an Arabic paragraph. */
    String ltr(String t) { return Loc.en ? t : "\u202A" + t + "\u202C"; }

    /** A signed figure: the sign and the number are one run so Arabic keeps them together, the unit follows. */
    String signed(double h) {
        // the month over month figure is hours, not units: it is a mean across every hospital he worked, and a
        // mean cannot be stated in one hospital's unit when two of them count different lengths
        int n = (int) Math.round(Math.abs(h));
        // two hours is the dual, which carries its own two: «+٢ ساعتين» would say it twice
        if (!Loc.en && Math.abs(n) == 2) return ltr(h >= 0 ? "+" : "\u2212") + " " + Loc.s(R.string.unit_hour_2);
        return ltr((h >= 0 ? "+" : "\u2212") + a.numLoc(n)) + " " + hourWord(n);
    }

    /** Days with the word agreeing with the count, for the leave note. */
    String daysWord(int n) {
        // one day is said as a word, not as «١ يوم», and the dual already says two, so it takes no digit either:
        // «٢ يومين» was the bug he caught on the Statistics line
        if (Loc.en) return MainActivity.ar(n) + " " + Loc.plural(n, R.string.day_1, R.string.day_2,
                R.string.day_few, R.string.day_many);
        int m = Math.abs(n) % 100;
        if (n == 1) return "يوم واحد";
        if (n == 2) return Loc.s(R.string.day_2);
        return MainActivity.ar(n) + " " + Loc.s(m >= 3 && m <= 10 ? R.string.day_few : R.string.day_many);
    }

    /** Hours with the word agreeing with the count: «٣ ساعات», «٢٧٫٥ ساعة». */
    String hoursWord(double h) { return a.hoursTxt(h); }
    /** The word alone, for a line that carries its own figures. */
    String hourWord(double h) {
        int n = Math.abs(h - Math.rint(h)) < 0.001 ? (int) Math.rint(h) : 11;
        if (Loc.en) return Loc.plural(n, R.string.unit_hour_1, R.string.unit_hour_2,
                R.string.unit_hour_few, R.string.unit_hour_many);
        int m = Math.abs(n) % 100;
        if (n == 2) return Loc.s(R.string.unit_hour_2);
        if (n == 1) return Loc.s(R.string.unit_hour_1);
        return Loc.s(m >= 3 && m <= 10 ? R.string.unit_hour_few : R.string.unit_hour_many);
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

        // the sheet's four above the detail: the page's shape and order, carrying our own figures
        Extras.St pv = a.ex.stats(-1);
        double dH = g.planned - pv.planned;

        LinearLayout tc = a.card(0);
        tc.addView(a.label(Loc.s(R.string.stat_targets)));
        List<Integer> hsT = a.hids();
        for (int q = 0; q < hsT.size(); q++) {
            final int i = hsT.get(q);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(q == 0 ? 10 : 7), 0, 0);
            View dot = new View(a);
            dot.setBackground(a.box(a.hospColor(i), 0, 999));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(7), dp(7));
            dlp.setMarginEnd(dp(6));
            row.addView(dot, dlp);
            row.addView(a.nameText(a.hospName(i), 13, MainActivity.TXT, true), new LinearLayout.LayoutParams(0, -2, 1));
            int tgt = a.hTarget(i);
            // the units worked on days that have come, over the units the target is worth at this hospital's own
            // shift length, then the hours. Counting entries here made an X worth one where its target charged two.
            String fig = (tgt > 0 ? a.unitNum(g.huPast[i]) + "/" + a.unitNum(DataLayer.unitsOf(tgt, a.unitOf(i))) + " · " : "")
                    + a.hrs(s.hh[i]) + (Loc.en ? "h" : " " + Loc.s(R.string.unit_hour_1));
            TextView fg = a.tv(fig, 13, MainActivity.MUTED, true);
            fg.setGravity(Gravity.END);
            fg.setMaxLines(1);
            row.addView(fg);
            row.setOnClickListener(v -> a.targetDialog(i));
            a.pressFx(row);
            tc.addView(row);
        }
        if (g.leaveCnt > 0) {
            // this line used to add both hospitals' leave hours into one figure and call it «الإجمالي», which reads
            // as a total of his targets. A leave day sits inside its own hospital's scheduled hours, so the line says
            // that in plain words and counts only the days, which are not a sum of shifts or of targets.
            TextView tn = a.tv(Loc.f(R.string.stat_totals_note, daysWord(g.leaveCnt)),
                    UiKit.T_MICRO, MainActivity.MUTED, false);
            tn.setPadding(0, dp(9), 0, 0);
            tc.addView(tn);
        }
        root.addView(tc);

        LinearLayout two = new LinearLayout(a);
        LinearLayout.LayoutParams twoLp = new LinearLayout.LayoutParams(-1, -2);
        twoLp.topMargin = dp(10);
        two.setLayoutParams(twoLp);
        // with no last month to compare against, the card states the month itself rather than a delta from nothing
        // a signed figure and a range of figures read left to right even in Arabic, so they carry an isolate
        // with no last month the card states the month's own hours: the figure alone, and the unit under it as a
        // phrase. It used to print the label and the hour word one after the other, which read «المجدول ساعة».
        two.addView(figCard(Loc.s(R.string.stat_mom),
                pv.planned > 0 ? signed(dH) : a.numLoc((int) Math.round(g.planned)),
                pv.planned > 0 ? ltr(a.numLoc((int) Math.round(pv.planned)) + UiKit.arrow() + a.numLoc((int) Math.round(g.planned)))
                        + " " + hourWord(g.planned)
                        : Loc.s(R.string.stat_hour_scheduled),
                pv.planned > 0 && dH < 0 ? MainActivity.MUTED : MainActivity.GREEN), a.weight());
        double[] rf = restFatigue(ps, pe, td);
        LinearLayout lc2 = new LinearLayout(a);
        lc2.setOrientation(LinearLayout.VERTICAL);
        lc2.setBackground(UiKit.M.flat ? a.box(MainActivity.DEEP, MainActivity.LINE, UiKit.M.radius)
                                       : Glass.surface(UiKit.M.radius, MainActivity.CYAN, 0.45f));
        lc2.setPadding(dp(12), dp(11), dp(12), dp(12));
        lc2.addView(a.label(Loc.s(R.string.stat_leave_sleep)));
        TextView lf = a.tv(MainActivity.ar(g.leaveCnt), UiKit.T_TITLE, MainActivity.TXT, true);
        lf.setPadding(0, dp(6), 0, 0);
        lc2.addView(lf);
        lc2.addView(a.tv(Loc.s(R.string.stat_in_target), UiKit.T_MICRO, MainActivity.MUTED, false));
        if (rf[1] > 0) {
            TextView sl = a.tv(Loc.f(R.string.stat_sleep_in, hoursWord(rf[1])), UiKit.T_MICRO, MainActivity.MUTED, false);
            sl.setPadding(0, dp(2), 0, 0);
            lc2.addView(sl);
        }
        LinearLayout.LayoutParams figLp = new LinearLayout.LayoutParams(0, -2, 1);
        figLp.setMarginStart(dp(8));
        two.addView(lc2, figLp);
        root.addView(two);

        LinearLayout rc = a.card(0);
        LinearLayout rh = new LinearLayout(a);
        rh.setGravity(Gravity.CENTER_VERTICAL);
        rh.addView(a.label(Loc.s(R.string.stat_rest)), new LinearLayout.LayoutParams(0, -2, 1));
        boolean ok = rf[0] >= 12;
        // rest between shifts is a length of time, not a count of shifts, so the chip says hours whatever the setting
        rh.addView(a.chip(Loc.s(ok ? R.string.stat_safe : R.string.stat_tight) + " · " + a.hrs(rf[0])
                        + (Loc.en ? "h" : " " + Loc.s(R.string.unit_hour_1)),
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
        for (int i = 0; i < g.weeks; i++) { wv[i] = g.wkWorkPast[i]; wl[i] =Loc.f(R.string.k65, MainActivity.ar(i + 1)); }
        Glass.Bars bars = new Glass.Bars(a, wv, wl, MainActivity.CYAN);
        wc.addView(bars, lp(-1, dp(150), 8));
        if (a.curAnim) bars.growIn(250);
        root.addView(wc);

        // shift types, weekend, streak ...
        LinearLayout sc = a.card(0);
        sc.addView(a.label(Loc.s(R.string.s205)));
        a.ex.statsInto(sc, s);
        root.addView(sc);

        // attendance log
        LinearLayout lc = a.card(0);
        lc.addView(a.tv(Loc.s(R.string.s212), 13, MainActivity.MUTED, true));
        for (int rowI = 0; rowI < 2; rowI++) {
            LinearLayout lr = new LinearLayout(a);
            lr.setPadding(0, dp(rowI == 0 ? 10 : 6), 0, 0);
            for (int q = rowI * 3; q < Math.min(MainActivity.ST_NAME.length, rowI * 3 + 3); q++) {
                LinearLayout b = new LinearLayout(a); b.setOrientation(LinearLayout.VERTICAL); b.setGravity(Gravity.CENTER);
                b.setBackground(Glass.surface(UiKit.rr(16), MainActivity.ST_COL[q], 0.3f)); b.setPadding(dp(2), dp(9), dp(2), dp(9));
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
