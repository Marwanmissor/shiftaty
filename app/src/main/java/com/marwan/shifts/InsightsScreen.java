package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;
import java.util.List;

/** Tab 3: numbers for the period you are looking at (actual roster only). */
class InsightsScreen extends Screen {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    InsightsScreen(MainActivity a) { super(a); }

    /** A pale card with a small label, one big figure and a line under it: the sheet's unit for a single fact. */
    View figCard(String label, String figure, String sub, int figureInk) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(sk().m.flat ? a.box(sk().deep, sk().line, sk().m.radius)
                                     : Glass.surface(sk().m.radius, sk().cyan, 0.45f));
        c.setPadding(dp(12), dp(11), dp(12), dp(12));
        c.addView(a.label(label));
        TextView f = a.tv(figure, UiKit.T_TITLE, figureInk, true);
        f.setPadding(0, dp(6), 0, 0);
        c.addView(f);
        TextView s2 = a.tv(sub, UiKit.T_MICRO, sk().muted, false);
        s2.setPadding(0, dp(3), 0, 0);
        c.addView(s2);
        return c;
    }

    /** A figure with its sign, or a range, kept in reading order inside an Arabic paragraph. */
    String ltr(String t) { return Loc.en ? t : "\u202A" + t + "\u202C"; }

    /**
     * The rest card reads the same analysis the warning card does (R-45): one shift used to make the average zero
     * and call the rest tight, and one zero-rest pair among long gaps disappeared into the average. No pair of
     * shifts at all is safe, and only a real rest warning makes the card say tight.
     */
    boolean restIsFine(Calendar ps, Calendar pe) {
        for (Fatigue.Warn f : a.ex.fatigueWarns(ps, pe)) if (f.type == Fatigue.REST) return false;
        return true;
    }

    /**
     * The written month: the same figures the screen prints, in a paragraph he can read or send. One line per hospital,
     * then the leave, the absence and what he owes, each only when there is something to say.
     */
    void summarySheet() {
        LinearLayout box = a.dialogBox();
        for (String line : MonthSummary.lines(a)) {
            TextView t = a.tv(line, UiKit.T_SMALL, sk().txt, false);
            t.setPadding(0, dp(4), 0, dp(4));
            Loc.direction(t);
            box.addView(t);
        }
        TextView send = a.pill(Loc.s(R.string.s194), sk().cyan, false);
        send.setText(Loc.s(R.string.k0));
        send.setOnClickListener(v -> a.shareText(MonthSummary.text(a)));
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(0, dp(12), 0, 0);
        bar.addView(send, new LinearLayout.LayoutParams(-2, -2));
        box.addView(bar);
        // the sheet was built and never shown: «ملخص الشهر» was a button that did nothing at all (the third
        // review, item 6)
        a.styled(box).show();
    }

    @Override void build(LinearLayout root) {
        Calendar td = a.today(), ps = a.periodStart(), pe = a.periodEnd();
        PeriodAgg g = PeriodAgg.of(a, ps, pe, td);
        Extras.St s = a.ex.stats();
        // «ملخص الشهر» moved from a pill under the header to the header's own share icon: it was the one control on
        // this page that opened a sheet, and it sat where the page's content starts (the sealed plan's Insights item)
        root.addView(header(Loc.s(R.string.s3), Loc.s(R.string.s199),
                iconBtnGlyph(Glyphs.SHARE, Loc.s(R.string.sum_btn), v -> summarySheet())));
        // the roster he is reading, on this page too: the figures below are one roster's, and the way to the others
        // should not be a trip to Today and back
        root.addView(a.rosterBar(), lp(-1, -2, 6));
        root.addView(periodNav(ps, pe), lp(-1, -2, 10));

        if (g.cnt == 0) {
            LinearLayout e = a.card(0);
            e.setGravity(Gravity.CENTER);
            e.setPadding(dp(16), dp(30), dp(16), dp(30));
            // no colour emoji outside the calendar: the empty month is drawn with the app's own calendar line, in
            // the same stroke weight as every other icon in the app
            View em = new Glyphs.Icon(a, Glyphs.CALENDAR, sk().muted);
            TextView et = a.tv(Loc.s(R.string.s200), 15, sk().muted, true); et.setGravity(Gravity.CENTER); et.setPadding(0, dp(8), 0, 0);
            e.addView(em, new LinearLayout.LayoutParams(dp(40), dp(40)));
            e.addView(et);
            root.addView(e);
            // the month is empty, not the page: the backup and review cards still belong here, because the end of a
            // month with nothing in it is exactly when a man wants to know whether his data is saved
            a.ex.addInfoCards(root);
            return;
        }

        // the sheet's four above the detail: the page's shape and order, carrying our own figures
        Extras.St pv = a.ex.stats(-1);

        LinearLayout tc = a.card(0);
        tc.addView(a.label(Loc.s(R.string.stat_targets)));
        List<Integer> hsT = a.records();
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
            row.addView(a.nameText(a.hospName(i), 13, sk().txt, true), new LinearLayout.LayoutParams(0, -2, 1));
            // attended over the roster in this hospital's own units, and under it the roster against the target
            Attendance at = Attendance.of(a, g, i);
            // «٧ من ٢١», the wording the Calendar card and the brief use: a bare slash reads either way round in Arabic
            TextView fg = a.tv(DataLayer.attendedOf(at), 13, sk().txt, true);
            fg.setGravity(Gravity.END);
            fg.setMaxLines(1);
            row.addView(fg);
            // the row opens the hospital's target sheet, so it carries the same chevron every other row that opens
            // something carries, at the trailing end where the reading direction puts it
            TextView go = a.tv(Loc.rtl ? "\u2039" : "\u203a", 16, sk().muted, true);
            go.setGravity(Gravity.CENTER);
            Loc.ltrRun(go);
            // the air is the count's own: the chevron reads left to right, so its own start is the wrong side in Arabic
            fg.setPaddingRelative(0, 0, dp(8), 0);
            row.addView(go);
            row.setOnClickListener(v -> a.targetDialog(i));
            a.pressFx(row);
            tc.addView(row);
            TextView cov = a.tv(DataLayer.coverageLine(at), UiKit.T_MICRO, DataLayer.coverageColor(at), false);
            cov.setPadding(dp(13), dp(1), 0, 0);
            tc.addView(cov);
        }
        if (g.leaveCnt > 0) {
            // this line used to add both hospitals' leave hours into one figure and call it «الإجمالي», which reads
            // as a total of his targets. A leave day sits inside its own hospital's scheduled hours, so the line says
            // that in plain words and counts only the days, which are not a sum of shifts or of targets.
            TextView tn = a.tv(Loc.f(R.string.stat_totals_note, DataLayer.daysWord(g.leaveCnt)),
                    UiKit.T_MICRO, sk().muted, false);
            tn.setPadding(0, dp(9), 0, 0);
            tc.addView(tn);
        }
        root.addView(tc);

        LinearLayout two = new LinearLayout(a);
        LinearLayout.LayoutParams twoLp = new LinearLayout.LayoutParams(-1, -2);
        twoLp.topMargin = dp(10);
        two.setLayoutParams(twoLp);
        // the roster at each hospital in its own shift units, beside last period's: hours across hospitals were
        // the only figure that used to fit here, and hours are no longer shown (decision 1)
        StringBuilder mom = new StringBuilder();
        // one line per record: a hospital and its second track count apart (his decision, 23 Dec)
        for (int h : a.records()) {
            if (mom.length() > 0) mom.append('\n');
            double now = a.unitsAt(g, h), before = DataLayer.unitsOf(a.ex.hoursAt(pv, h), a.unitOf(h));
            mom.append(a.hospNameShort(h)).append(' ').append(a.unitNum(now));
            // said in words: a sign and a bracket beside Arabic digits come apart on a right-to-left line, and «(−٣)»
            // was drawn as «−)(٣»
            double diff = now - before;
            if (pv.shifts > 0) mom.append(" \u00b7 ").append(Math.abs(diff) < 0.001 ? Loc.s(R.string.mom_same)
                    : Loc.f(diff > 0 ? R.string.mom_more : R.string.mom_fewer, a.unitNum(Math.abs(diff))));
        }
        two.addView(figCard(Loc.s(R.string.stat_mom), mom.toString(),
                Loc.s(pv.shifts > 0 ? R.string.stat_mom_sub : R.string.stat_roster_sub), sk().txt), a.weight());
        boolean ok = restIsFine(ps, pe);
        LinearLayout lc2 = new LinearLayout(a);
        lc2.setOrientation(LinearLayout.VERTICAL);
        lc2.setBackground(sk().m.flat ? a.box(sk().deep, sk().line, sk().m.radius)
                                       : Glass.surface(sk().m.radius, sk().cyan, 0.45f));
        lc2.setPadding(dp(12), dp(11), dp(12), dp(12));
        lc2.addView(a.label(Loc.s(R.string.stat_leave_sleep)));
        TextView lf = a.tv(MainActivity.ar(g.leaveCnt), UiKit.T_TITLE, sk().txt, true);
        lf.setPadding(0, dp(6), 0, 0);
        lc2.addView(lf);
        // the line under the leave count says which rule the number follows: counted in the target, or deducted from
        // it. It always said "counted", which was untrue for a leave day he had marked as deducted
        boolean anyDeducted = false;
        for (double d : g.huDeducted) if (d > 0.0001) { anyDeducted = true; break; }
        lc2.addView(a.tv(Loc.s(anyDeducted ? R.string.leave_deduct_target : R.string.stat_in_target),
                UiKit.T_MICRO, sk().muted, false));
        LinearLayout.LayoutParams figLp = new LinearLayout.LayoutParams(0, -2, 1);
        figLp.setMarginStart(dp(8));
        two.addView(lc2, figLp);
        root.addView(two);

        LinearLayout rc = a.card(0);
        LinearLayout rh = new LinearLayout(a);
        rh.setGravity(Gravity.CENTER_VERTICAL);
        rh.addView(a.label(Loc.s(R.string.stat_rest)), new LinearLayout.LayoutParams(0, -2, 1));
        // a warning with no figure: the chip and the line say whether the rest is fine, never how many hours
        // the chip's tint stays the theme's colour; the label on it is ink, so it takes the text-safe one
        rh.addView(a.chip(Loc.s(ok ? R.string.stat_safe : R.string.stat_tight),
                UiKit.al(0x1E, ok ? sk().green : sk().amber),
                ok ? sk().greenTxt : sk().amberTxt, true));
        rc.addView(rh);
        TextView rl = a.tv(Loc.s(ok ? R.string.stat_rest_ok : R.string.stat_rest_low), UiKit.T_SMALL, sk().txt, true);
        rl.setPadding(0, dp(7), 0, 0);
        rc.addView(rl);
        root.addView(rc);
        // rest and night-run warnings: null when there is nothing to say. The weekly limit that used to warn here is
        // gone with its field and its model (reviewer item 1).
        View fat = a.ex.fatigueCard(ps, pe);
        if (fat != null) root.addView(fat, lp(-1, -2, 10));

        // shifts attended per week, bars grow in: a week still ahead adds nothing until its days come. The bars are
        // one record's own units - a hospital and its track count apart (his decision, 23 Dec) - so the card carries
        // a chip per record and follows the one chosen rather than adding two records' units into a number that
        // means nothing
        LinearLayout wc = a.card(0);
        List<Integer> wkRecs = a.records();
        int wkSel = a.sp.getInt("wkSel", wkRecs.isEmpty() ? 0 : wkRecs.get(0));
        if (!wkRecs.contains(wkSel)) wkSel = wkRecs.isEmpty() ? 0 : wkRecs.get(0);
        wc.addView(a.label(Loc.s(R.string.s201) + (wkRecs.isEmpty() ? "" : " \u00b7 " + a.hospNameShort(wkSel))));
        if (wkRecs.size() > 1) wc.addView(weekPicker(wkRecs, wkSel));
        double[] wv = new double[g.weeks];
        String[] wl = new String[g.weeks];
        double weekTotal = 0;
        for (int i = 0; i < g.weeks; i++) { wv[i] = g.wkPast[i][wkSel]; wl[i] =Loc.f(R.string.k65, MainActivity.ar(i + 1)); weekTotal += wv[i]; }

        // a cycle with no shift in it has nothing to draw: five week labels over an empty frame read as a broken
        // chart rather than as a cycle he did not work, so the bars give way to one line that says so
        if (weekTotal <= 0) {
            TextView none = a.tv(Loc.s(R.string.week_none), UiKit.T_SMALL, sk().muted, false);
            none.setPadding(0, dp(9), 0, dp(6));
            wc.addView(none);
        } else {
            Glass.Bars bars = new Glass.Bars(a, wv, wl, sk().cyan);
            wc.addView(bars, lp(-1, dp(150), 8));
            if (a.curAnim) bars.growIn(250);
        }
        root.addView(wc);

        // attendance log
        LinearLayout lc = a.card(0);
        lc.addView(a.tv(Loc.s(R.string.s212), 13, sk().muted, true));
        // how many of each shift type he worked this period, one line per hospital: he counts per hospital and never
        // summed, and the single line that stood here added every hospital into four numbers that had no room for A
        // or B and counted them as D
        // one line per record: a hospital and its second track count apart (his decision, 23 Dec)
        for (int h : a.records()) {
            String kinds = a.ex.kindsLine(s, h);
            if (kinds.length() == 0) continue;
            lc.addView(a.tv(a.hospName(h) + ": " + kinds, 12, sk().muted, false));
        }
        // the run of days that closed without lateness: the number is already counted, this is the line that says it
        // (his list of 24 December, item 3)
        int streak = a.lateFreeStreak();
        if (streak > 0) {
            TextView sl = a.tv(streak == 1 ? Loc.s(R.string.streak_one)
                            : Loc.f(R.string.streak_line, MainActivity.ar(streak)),
                    12, sk().green, true);
            sl.setPadding(0, dp(8), 0, 0);
            lc.addView(sl);
        }
        for (int rowI = 0; rowI < 2; rowI++) {
            LinearLayout lr = new LinearLayout(a);
            lr.setPadding(0, dp(rowI == 0 ? 10 : 6), 0, 0);
            for (int q = rowI * 3; q < Math.min(MainActivity.ST_NAME.length, rowI * 3 + 3); q++) {
                LinearLayout b = new LinearLayout(a); b.setOrientation(LinearLayout.VERTICAL); b.setGravity(Gravity.CENTER);
                b.setBackground(Glass.surface(sk().m.radiusPill, MainActivity.ST_COL[q], 0.3f)); b.setPadding(dp(2), dp(9), dp(2), dp(9));
                TextView n = a.tv(MainActivity.ar(g.stc[q]), 22, MainActivity.ST_COL[q], true); n.setGravity(Gravity.CENTER);
                TextView l = a.tv(MainActivity.ST_NAME[q], 11, sk().muted, false); l.setGravity(Gravity.CENTER);
                b.addView(n); b.addView(l);
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1); cl.setMargins(dp(3), 0, dp(3), 0);
                lr.addView(b, cl);
            }
            lc.addView(lr);
        }
        for (int q = 0; q < g.ded.size() && q < 6; q++) {
            TextView dn = a.tv("✕ " + g.ded.get(q), 12, UiKit.readable(0xFFFF5470, sk().card, sk().txt, 4.5), false);
            dn.setPadding(0, dp(6), 0, 0);
            // a deduction he can read is a day he can open: the line was a dead label. The key comes with the line
            // from the same walk, so this opens the day it names and never another deduction's day
            if (q < g.dedKeys.size()) {
                final String key = g.dedKeys.get(q);
                dn.setOnClickListener(v -> {
                    android.content.Intent in = new android.content.Intent();
                    in.putExtra("day", key);
                    a.openDayFromIntent(in);
                });
                a.pressFx(dn);
            }
            lc.addView(dn);
        }
        root.addView(lc);
        a.ex.addInfoCards(root);
    }

    /**
     * The record buttons over the weekly chart: one per record, in a row that wraps (reviewer M14). They sat in one
     * row that neither wrapped nor scrolled, so with five records the last buttons ran off the card and could not be
     * tapped at all.
     */
    View weekPicker(List<Integer> recs, int sel) {
        FlowRow pick = new FlowRow(a, dp(6));
        pick.setPadding(0, dp(6), 0, 0);
        for (final int h : recs) {
            TextView chip = a.pill(a.hospNameShort(h), h == sel ? sk().cyan : sk().muted, h == sel);
            chip.setPadding(dp(8), dp(3), dp(8), dp(3));
            chip.setOnClickListener(v -> { a.sp.edit().putInt("wkSel", h).apply(); a.render(); });
            pick.addView(chip, new LinearLayout.LayoutParams(-2, -2));
        }
        return pick;
    }
}
