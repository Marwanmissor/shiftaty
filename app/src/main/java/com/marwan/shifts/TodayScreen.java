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

    /** Which rendering of the same content the screen draws: 0 the current cards, 1 focus, 2 printed roster. */
    static int VARIANT = 0;

    @Override void build(LinearLayout root) {
        Calendar td = a.today();
        if (VARIANT == 1) { buildFocus(root, td); return; }
        if (VARIANT == 2) { buildRoster(root, td); return; }
        if (VARIANT == 3) { buildWeek(root, td); return; }
        buildPanel(root, td);
    }

    /** The kind in the word he uses for it: داي and نايت in Arabic, Day and Night in English. */
    static String kindWord(int k) {
        String n = MainActivity.KIND_NAME[k];
        if ("D".equals(n)) return Loc.s(R.string.kw_d);
        if ("N".equals(n)) return Loc.s(R.string.kw_n);
        return n;
    }

    /**
     * The letter the strip puts over each day: the one that tells the days apart, Saturday first, the way the
     * sheet sets them. The first letter is useless in Arabic - six of the seven names start with an alif.
     */
    static String dayLetter(int wd) {
        if (Loc.en) return DAY_LETTER_EN[wd % 7];
        return DAY_LETTER[wd % 7];
    }

    static final String[] DAY_LETTER = {"س", "ح", "ن", "ث", "ر", "خ", "ج"};
    /** The first letter is not enough in English either: Saturday and Sunday, Tuesday and Thursday share one. */
    static final String[] DAY_LETTER_EN = {"Sa", "Su", "M", "Tu", "W", "Th", "F"};

    /** The short code the roster uses for a kind: د and ن for day and night, the shift's own letter otherwise. */
    static String kindCode(int k) {
        String n = MainActivity.KIND_NAME[k];
        if (Loc.en) return n;
        if ("D".equals(n)) return "د";
        if ("N".equals(n)) return "ن";
        return n;
    }

    void pill(LinearLayout row, String cap, String v) {
        LinearLayout p = new LinearLayout(a);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setGravity(Gravity.CENTER);
        p.setBackground(Glass.faint(14));
        p.setPadding(dp(4), dp(8), dp(4), dp(8));
        p.addView(a.tv(v + " " + Loc.s(R.string.tod_shift), UiKit.T_SMALL, MainActivity.TXT, true));
        TextView t = a.tv(cap, UiKit.T_MICRO, MainActivity.MUTED, false);
        t.setGravity(Gravity.CENTER);
        p.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginEnd(dp(6));
        row.addView(p, lp);
    }

    void chipBtn(LinearLayout row, String t, int stv, int bit, int on, final Runnable tap) {
        boolean sel = (stv & bit) != 0;
        // the label sits on a fill of its own colour, so it takes the ink that reads on that fill in either theme
        TextView ch = a.tv(t, UiKit.T_SMALL, sel ? UiKit.inkOnSolid(on) : MainActivity.TXT, sel);
        ch.setGravity(Gravity.CENTER);
        ch.setPadding(dp(6), dp(7), dp(6), dp(7));
        ch.setBackground(sel ? Glass.solidBox(14, on, 0, 0)
                : Glass.solidBox(14, 0, UiKit.al(0x30, MainActivity.MUTED), 1));
        ch.setContentDescription(t);
        ch.setOnClickListener(v -> tap.run());
        a.pressFx(ch);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginEnd(dp(6));
        row.addView(ch, lp);
    }

    /** The hospitals that carry a target, in the order the app lists them. */
    int[] targetHospitals() {
        int n = 0;
        for (int h = 0; h < 10; h++) if (a.hTarget(h) > 0) n++;
        int[] r = new int[n];
        n = 0;
        for (int h = 0; h < 10; h++) if (a.hTarget(h) > 0) r[n++] = h;
        return r;
    }

    /** One hospital's target in its own units: its stored hours over the unit he picked for it. */
    double unitsTargetAt(int h) { return DataLayer.unitsOf(a.hTarget(h), a.unitOf(h)); }

    /**
     * What he attended at one hospital, in that hospital's own units, on the days that have come. The aggregate
     * already holds units, so this is a read and not a conversion: dividing by the unit again made every figure
     * on this screen a twelfth of the truth, and the ring beside it read eight per cent for a full target.
     */
    double unitsWorkedAt(PeriodAgg g, int h) { return g.huPast[h]; }

    /**
     * The figure the screen is about, once per hospital that has a target: what he attended there, in that
     * hospital's own unit. A unit is the length of that hospital's own shift, so two hospitals' units are two
     * different lengths and there is no honest number that adds them: each row reads its own attended figure over
     * its own target, and nothing here is a sum across hospitals.
     */
    LinearLayout perHospital(PeriodAgg g, int step, int ringDp, String ringHint) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        int[] hs = targetHospitals();
        // one ring per hospital, so the element he chose stays and the figure inside it is that hospital's own.
        // Past four hospitals a ring at this size is decoration, and the rows run the full width instead.
        boolean rings = hs.length > 0 && hs.length <= 4;
        for (int i = 0; i < hs.length; i++) {
            int h = hs[i];
            double tgt = unitsTargetAt(h), got = unitsWorkedAt(g, h);
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            if (i > 0) r.setPadding(0, dp(6), 0, 0);
            LinearLayout text = new LinearLayout(a);
            text.setOrientation(LinearLayout.VERTICAL);
            text.addView(f(a.hospNameShort(h), F_MICRO, MainActivity.MUTED, false));
            // the figure is what he attended at this hospital, in its own unit. The remainder used to be the figure
            // here, which printed ٠ the day he was exactly on target and −٤ the day he was past it; both are numbers
            // he would call wrong, and he would be right. What is left over is a word on the line under the figure.
            TextView big = f(a.unitNum(got), step, MainActivity.TXT, true);
            big.setTypeface(Fonts.title());
            big.setIncludeFontPadding(false);
            text.addView(big);
            double rem = tgt - got;
            String left = rem > 0.0001 ? Loc.f(R.string.tod_rem_left, a.unitNum(rem))
                    : rem < -0.0001 ? Loc.f(R.string.tod_rem_over, a.unitNum(-rem))
                    : Loc.s(R.string.tod_rem_done);
            text.addView(f(Loc.f(R.string.tod_target_line, a.unitNum(tgt)) + " · " + left,
                    F_MICRO, MainActivity.MUTED, false));
            // the name and the figure stay at the row's right edge, the ring anchors the left edge, and the row
            // spans the card: two ends of one dashboard row, not two islands with a dead band between them
            text.setGravity(Gravity.END);
            r.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
            if (rings) {
                int pct = (int) Math.round(100.0 * got / tgt);
                Glass.Ring ring = new Glass.Ring(a, pct, 0, 100, false, a.numLoc(pct) + "%",
                        hs.length == 1 ? ringHint : "");
                ring.arcColor = 0xFF3B6FD4;
                // with more than one hospital the ring is the row's anchor, so it is drawn larger than the single
                // hospital's, where the figure and the ring already share one centred group
                int d = hs.length == 1 ? ringDp : Math.max(72, ringDp);
                r.addView(ring, new LinearLayout.LayoutParams(dp(d), dp(d)));
            }
            col.addView(r, new LinearLayout.LayoutParams(-1, -2));
        }
        return col;
    }

    /**
     * The block the four directions share: a row per hospital, and the ring only when a single hospital carries a
     * target, because a ring over two hospitals would be the summed figure again under another shape.
     */
    LinearLayout heroRow(PeriodAgg g, int ringDp, String ringHint) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int[] hs = targetHospitals();
        if (hs.length == 0) {
            // with no target anywhere there is still one attended figure per hospital, in that hospital's own
            // unit: a single figure here was every hospital's units added up, which is the sum he forbade
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            boolean any = false;
            for (int h : a.hids()) {
                double got = unitsWorkedAt(g, h);
                if (got <= 0.0001) continue;
                any = true;
                LinearLayout t = new LinearLayout(a);
                t.setOrientation(LinearLayout.VERTICAL);
                t.setGravity(Gravity.END);
                t.addView(f(a.hospNameShort(h), F_MICRO, MainActivity.MUTED, false));
                TextView v = f(a.unitNum(got), F_TITLE, MainActivity.TXT, true);
                v.setTypeface(Fonts.title());
                v.setIncludeFontPadding(false);
                t.addView(v);
                t.addView(f(Loc.s(R.string.tod_attended), F_MICRO, MainActivity.MUTED, false));
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
                if (any && col.getChildCount() > 0) tlp.topMargin = dp(6);
                col.addView(t, tlp);
            }
            if (!any) {
                col.addView(f(Loc.s(R.string.tod_attended), F_BODY, MainActivity.MUTED, false));
                TextView only = f(a.unitNum(0), F_HERO, MainActivity.TXT, true);
                only.setTypeface(Fonts.title());
                only.setIncludeFontPadding(false);
                col.addView(only);
            }
            TextView set = f(Loc.s(R.string.tod_no_target), F_BODY, MainActivity.CYAN, true);
            set.setPadding(0, dp(4), 0, 0);
            set.setOnClickListener(v -> a.targetDialog(0));
            col.addView(set);
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            return row;
        }
        row.addView(perHospital(g, hs.length == 1 ? F_HERO : F_TITLE, ringDp, ringHint),
                new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    /** The moon and its hint beside the sun, as the sheet's header has them. */
    View moonBlock() {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView hint = f(Loc.s(R.string.awake_hint), F_MICRO, MainActivity.MUTED, false);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-2, -2);
        hlp.setMarginEnd(dp(4));
        row.addView(hint, hlp);
        TextView moon = f("\u263E", F_TITLE, MainActivity.MUTED, false);
        moon.setGravity(Gravity.CENTER);
        moon.setContentDescription(Loc.s(R.string.awake_hint));
        moon.setOnClickListener(v -> a.switchTheme(!a.LIGHT));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(28), dp(28));
        mlp.setMarginEnd(dp(2));
        row.addView(moon, mlp);
        row.addView(a.themeToggle(), new LinearLayout.LayoutParams(dp(32), dp(32)));
        return row;
    }

    /**
     * One type scale for the day screen: four steps, two weights. Nothing on this screen is set at a size that is
     * not one of these four, and nothing is set in a weight other than regular or semibold.
     *
     *   F_HERO  40sp  semibold  the one number the screen is about (the ring draws its own figure inside itself)
     *   F_TITLE 20sp  semibold  the screen title, a card's title, the basmala's step in its own face
     *   F_BODY  15sp  both      every row: labels, values, chips, shift names, prayer names and times
     *   F_MICRO 12sp  both      the dates under the title, week letters and codes, captions, the quiet lines
     *
     * A line that only worked at some other size was fixed rather than given a size: the caption under the number
     * is one line at F_MICRO because it is a caption, not because 13sp happened to fit.
     */
    static final int F_HERO = 40, F_TITLE = 20, F_BODY = 15, F_MICRO = 12;

    /** The scale's two weights: regular, and semibold. */
    TextView f(String t, int step, int colour, boolean semi) {
        TextView v = a.tv(t, step, colour, false);
        if (semi) v.setTypeface(Fonts.title());
        return v;
    }

    /** A label that stands on its own gets its capital in English; the strings are written for inline use. */
    static String cap(String t) {
        return Loc.en && t.length() > 0 ? Character.toUpperCase(t.charAt(0)) + t.substring(1) : t;
    }

    /**
     * The hospital split and the leave and absence he counts himself, as one quiet line. The names are the short
     * ones here - the words every hospital shares are dropped - so the line holds a single row in both languages.
     * If shortening ever made two hospitals look alike, both go back to their full names rather than confuse them.
     */
    String splitLine(PeriodAgg g) {
        // the hospitals' own counts are the block above's job now; what is left here is the two things that are
        // neither attended nor scheduled, so nothing on the line is a sum across hospitals
        if (g.leaveCnt == 0 && g.absentCnt == 0) return "";
        return Loc.s(R.string.tod_leave) + " " + a.numLoc(g.leaveCnt) + "  ·  "
                + Loc.s(R.string.tod_absent) + " " + a.numLoc(g.absentCnt);
    }

    /** A figure in tabular form, so a column of numbers scans down instead of wandering. */
    TextView figure(String t, int size, int colour) {
        TextView v = a.tv(t, size, colour, true);
        v.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        v.setIncludeFontPadding(false);
        return v;
    }

    LinearLayout clockRow(int[] s) {
        LinearLayout times = new LinearLayout(a);
        times.setOrientation(LinearLayout.HORIZONTAL);
        times.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        times.setGravity(Gravity.CENTER_VERTICAL);
        times.addView(clock(a, hhmm(ShiftStore.START_MIN[s[0]])));
        times.addView(clock(a, "–"));
        times.addView(clock(a, hhmm(ShiftStore.END_MIN[s[0]])));
        return times;
    }

    View focusChips(final int[] s, final Calendar day) {
        int stv = s.length > 2 ? s[2] : 0;
        final String key = MainActivity.key(day);
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.VERTICAL);
        chips.setPadding(0, dp(4), 0, 0);
        LinearLayout r1 = new LinearLayout(a);
        chipBtn(r1, Loc.s(R.string.st_early), stv, ShiftStore.ST_EARLY, MainActivity.GREEN, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_EARLY));
        chipBtn(r1, Loc.s(R.string.st_late), stv, ShiftStore.ST_LATE, MainActivity.AMBER, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_LATE));
        chipBtn(r1, Loc.s(R.string.st_deduct), stv, ShiftStore.ST_DEDUCT, MainActivity.MUTED, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_DEDUCT));
        chips.addView(r1);
        LinearLayout r2 = new LinearLayout(a);
        chipBtn(r2, Loc.s(R.string.st_leave), stv, ShiftStore.ST_LEAVE, MainActivity.MUTED, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_LEAVE));
        chipBtn(r2, Loc.s(R.string.st_absent), stv, ShiftStore.ST_ABSENT, MainActivity.MUTED, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_ABSENT));
        chips.addView(r2);
        return chips;
    }

    /** The next shift in hand: the one running now, else the next to start, else the next inside the period. */
    int[] nextShift(Calendar td) {
        final long now = System.currentTimeMillis();
        Calendar y = (Calendar) td.clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        for (int[] s : work(y))
            if (at(y, ShiftStore.START_MIN[s[0]]) <= now && now < endAt(y, s)) return s;
        int[] soon = null;
        long best = Long.MAX_VALUE;
        for (int[] s : work(td)) {
            long st = at(td, ShiftStore.START_MIN[s[0]]);
            if (st <= now && now < endAt(td, s)) return s;
            if (st > now && st < best) { best = st; soon = s; }
        }
        if (soon != null) return soon;
        Calendar d = (Calendar) td.clone();
        for (int i = 0; i < 40; i++) {
            d.add(Calendar.DAY_OF_MONTH, 1);
            long b2 = Long.MAX_VALUE;
            for (int[] s : work(d)) {
                long st = at(d, ShiftStore.START_MIN[s[0]]);
                if (st > now && st < b2) { b2 = st; soon = s; }
            }
            if (soon != null) return soon;
        }
        return null;
    }

    /** The day the next shift falls on. */
    Calendar nextShiftDay(Calendar td) {
        int[] s = nextShift(td);
        if (s == null) return td;
        final long now = System.currentTimeMillis();
        Calendar y = (Calendar) td.clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        for (int[] x : work(y))
            if (at(y, ShiftStore.START_MIN[x[0]]) <= now && now < endAt(y, x)) return y;
        for (int[] x : work(td))
            if (at(td, ShiftStore.START_MIN[x[0]]) <= now && now < endAt(td, x)) return td;
        Calendar d = (Calendar) td.clone();
        for (int i = 0; i < 40; i++) {
            for (int[] x : work(d)) {
                if (x[0] == s[0] && x[1] == s[1] && at(d, ShiftStore.START_MIN[x[0]]) > now) return d;
            }
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        return td;
    }

    /** When the shift ends: a night shift runs past midnight, so its end lands on the following day. */
    long endAt(Calendar d, int[] s) {
        long en = at(d, ShiftStore.END_MIN[s[0]]);
        return ShiftStore.END_MIN[s[0]] <= ShiftStore.START_MIN[s[0]] ? en + 24L * 3600L * 1000L : en;
    }

    /** How far off the shift is: to its start when it is still ahead, to its end when it is running now. */
    String countdown(int[] s, Calendar day) {
        final long now = System.currentTimeMillis();
        long st = at(day, ShiftStore.START_MIN[s[0]]), en = endAt(day, s);
        if (st <= now && now < en) return Loc.s(R.string.tod_ends_in) + " " + span(en - now);
        return Loc.s(R.string.tod_starts_in) + " " + span(Math.max(0, st - now));
    }

    String span(long ms) { return left(ms); }

    long nextShiftAt(Calendar td) {
        int[] s = nextShift(td);
        if (s == null) return 0;
        return at(nextShiftDay(td), ShiftStore.START_MIN[s[0]]);
    }

    /**
     * The header every direction carries, because it is the same content in all of them: the basmala in the face
     * drawn for its tashkeel, the day, then the Gregorian date and the Hijri date on one line.
     */
    LinearLayout headBlock(Calendar td, boolean tinted) {
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(4), 0, dp(4), 0);
        if (tinted) head.setBackground(Glass.solidBox(0, UiKit.al(0x14, MainActivity.TXT), 0, 0));
        TextView bs = f(Loc.s(R.string.bismillah), Loc.en ? F_MICRO : F_BODY, MainActivity.MUTED, false);
        if (!Loc.en) bs.setTypeface(Fonts.basmala());
        bs.setIncludeFontPadding(false);
        // English needs two lines for the same words; Arabic fits one. It wraps rather than clipping.
        head.addView(bs);
        LinearLayout hr = new LinearLayout(a);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        hr.setPadding(0, dp(2), 0, 0);
        hr.addView(f(Loc.s(R.string.k53), F_TITLE, MainActivity.TXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        hr.addView(moonBlock());
        head.addView(hr);
        int wd = (td.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        head.addView(f(MainActivity.DAYS[wd] + " " + MainActivity.ar(td.get(Calendar.DAY_OF_MONTH)) + " "
                + MainActivity.MONTHS[td.get(Calendar.MONTH)] + "  ·  " + Hijri.label(td),
                F_MICRO, MainActivity.MUTED, false));
        return head;
    }

    // ---- direction A: one number owns the screen ----

    void buildFocus(LinearLayout root, Calendar td) {
        final PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), td);

        root.addView(headBlock(td, false));

        LinearLayout hero = heroRow(g, 84, Loc.s(R.string.tod_of_target));
        hero.setPadding(dp(4), dp(4), dp(4), dp(2));
        root.addView(hero);

        View accent = new View(a);
        accent.setBackgroundColor(MainActivity.CYAN);
        root.addView(accent, new LinearLayout.LayoutParams(-1, dp(2)));

        root.addView(prayerCard(td));
        root.addView(focusComing(td));
        root.addView(focusWeek(td));
    }

    /** The coming days as plain rows, no card around them. */
    View focusComing(Calendar td) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(4), dp(4), dp(4), dp(2));
        c.addView(f(Loc.s(R.string.tod_coming), F_BODY, MainActivity.MUTED, true));
        int[] s = nextShift(td);
        Calendar day = nextShiftDay(td);
        if (s == null) {
            c.addView(f(Loc.s(R.string.tc_off), F_TITLE, MainActivity.TXT, true));
            return c;
        }
        final long when = nextShiftAt(td);
        final TextView head = f("", F_BODY, MainActivity.MUTED, true);
        head.setPadding(0, dp(6), 0, dp(10));
        c.addView(head);
        live(head, () -> countdown(s, day) + "  ·  " + kindWord(s[0]));
        int wd = (day.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        LinearLayout r1 = new LinearLayout(a);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        r1.addView(f(dayCap(day, td), F_BODY, MainActivity.TXT, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        r1.addView(f(kindWord(s[0]) + " · " + a.hospName(s[1]), F_BODY, MainActivity.TXT, true));
        c.addView(r1);
        LinearLayout r2 = new LinearLayout(a);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        r2.setPadding(0, dp(4), 0, 0);
        r2.addView(f(MainActivity.key(day).equals(MainActivity.key(td))
                ? MainActivity.DAYS[wd] + " " + MainActivity.ar(day.get(Calendar.DAY_OF_MONTH)) : "", F_MICRO,
                MainActivity.MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
        r2.addView(clockRow(s));
        c.addView(r2);
        c.addView(focusChips(s, day));
        Calendar tm = (Calendar) td.clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        List<int[]> w1 = work(tm);
        if (!w1.isEmpty()) c.addView(focusDayLine(Loc.s(R.string.tc_tomorrow), w1.get(0)));
        for (int i = 2; i < 10; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> w = work(d);
            if (w.isEmpty()) continue;
            int wdn = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            TextView after = f(Loc.s(R.string.tod_after) + ": " + MainActivity.DAYS[wdn] + " "
                    + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)) + " — " + kindWord(w.get(0)[0]) + "  ● "
                    + a.hospName(w.get(0)[1]), F_BODY, MainActivity.MUTED, false);
            c.addView(after, new LinearLayout.LayoutParams(-1, -2));
            break;
        }
        return c;
    }

    View focusDayLine(String cap, int[] s) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(10), 0, 0);
        r.addView(f(cap, F_BODY, MainActivity.TXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(f(kindWord(s[0]) + " · " + a.hospName(s[1]), F_BODY, MainActivity.TXT, true));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.setMarginStart(dp(8));
        r.addView(clockRow(s), clp);
        return r;
    }

    /**
     * The week as one row: the day's letter small above the shift's code, in every cell and in every direction, so
     * the strip reads as a week instead of as words ("T N", "F N"). The row keeps a floor of its own so its shape
     * does not depend on what it has to fit into, and it grows past that floor when the text needs the room: a
     * fixed height clipped both lines at a large font scale.
     */
    View weekLine(Calendar td) {
        LinearLayout strip = new LinearLayout(a);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        strip.setMinimumHeight(dp(36));
        LinearLayout row = new LinearLayout(a);
        for (int i = 0; i < 7; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            int wd = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            List<int[]> w = work(d);
            LinearLayout cell = new LinearLayout(a);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView letter = f(dayLetter(wd), F_MICRO, MainActivity.MUTED, false);
            letter.setGravity(Gravity.CENTER);
            letter.setIncludeFontPadding(false);
            cell.addView(letter);
            TextView code = f(w.isEmpty() ? "\u2014" : kindCode(w.get(0)[0]), F_BODY,
                    w.isEmpty() ? MainActivity.MUTED : MainActivity.TXT, true);
            code.setGravity(Gravity.CENTER);
            code.setIncludeFontPadding(false);
            cell.addView(code);
            row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        strip.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return strip;
    }

    /** The week under a rule: the letter over the code in every cell, the strip a fixed row of its own. */
    View focusWeek(Calendar td) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(4), dp(6), dp(4), dp(2));
        c.addView(a.rule());
        c.addView(weekLine(td));
        c.addView(a.rule());
        return c;
    }


    // ---- direction B: the printed roster ----

    /** A ruled line of the sheet: the label on the leading edge, the figure in the same column every time. */
    View sheetRow(String label, String value, int valueColour, int size) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(f(label, F_BODY, MainActivity.MUTED, false));
        r.addView(leader(), leaderParams());
        TextView v = figure(value, size, valueColour);
        v.setGravity(Gravity.END);
        r.addView(v);
        return r;
    }

    /** The dots that carry the eye from a label to its figure, so the row reads as one line. */
    View leader() {
        TextView d = f("· · · · · · · · · · · · · · · · · · · · · · · · · · · · · ·",
                F_MICRO, UiKit.al(0x55, MainActivity.MUTED), false);
        d.setSingleLine(true);
        d.setEllipsize(android.text.TextUtils.TruncateAt.END);
        d.setGravity(Gravity.CENTER);
        return d;
    }

    LinearLayout.LayoutParams leaderParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginStart(dp(8));
        lp.setMarginEnd(dp(8));
        return lp;
    }

    void buildRoster(LinearLayout root, Calendar td) {
        final PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), td);

        LinearLayout band = headBlock(td, true);
        band.setPadding(dp(14), dp(2), dp(14), dp(2));
        root.addView(band);
        View bandRule = new View(a);
        bandRule.setBackgroundColor(MainActivity.CYAN);
        root.addView(bandRule, new LinearLayout.LayoutParams(-1, dp(2)));

        LinearLayout tbl = new LinearLayout(a);
        tbl.setOrientation(LinearLayout.VERTICAL);
        tbl.setPadding(dp(14), 0, dp(14), 0);
        int[] hs = targetHospitals();
        for (int h : hs) {
            double tgt = unitsTargetAt(h), got = unitsWorkedAt(g, h);
            // one hospital, two printed rows: what he attended of its target, and what is left of it. Cramming
            // both figures into one row clipped the remainder, which on a sheet is worse than a second line.
            tbl.addView(sheetRow(a.hospNameShort(h), a.unitNum(got) + " " + Loc.s(R.string.tod_out_of) + " "
                    + a.unitNum(tgt), MainActivity.TXT, F_BODY));
            tbl.addView(a.rule());
            tbl.addView(sheetRow(cap(Loc.s(R.string.tod_left)),
                    a.unitNum(Math.max(0, tgt - got)), MainActivity.TXT, F_TITLE));
            tbl.addView(a.rule());
        }
        if (hs.length == 1) {
            tbl.addView(a.rule());
            LinearLayout rr = new LinearLayout(a);
            rr.setGravity(Gravity.CENTER_VERTICAL);
            rr.setPadding(0, dp(1), 0, dp(1));
            rr.addView(f(Loc.s(R.string.tod_of_target), F_BODY, MainActivity.MUTED, false));
            rr.addView(leader(), leaderParams());
            int pct = (int) Math.round(100.0 * unitsWorkedAt(g, hs[0]) / unitsTargetAt(hs[0]));
            Glass.Ring ring = new Glass.Ring(a, pct, 0, 100, false, a.numLoc(pct) + "%", "");
            ring.arcColor = 0xFF3B6FD4;
            rr.addView(ring, new LinearLayout.LayoutParams(dp(46), dp(46)));
            tbl.addView(rr);
        }
        if (hs.length == 0) {
            TextView set = f(Loc.s(R.string.tod_no_target), F_BODY, MainActivity.CYAN, true);
            set.setPadding(0, dp(10), 0, dp(10));
            set.setOnClickListener(v -> a.targetDialog(0));
            tbl.addView(set);
        }
        root.addView(tbl);
        TextView split = f(splitLine(g), F_MICRO, MainActivity.MUTED, false);
        split.setPadding(dp(14), 0, dp(14), 0);
        root.addView(split, new LinearLayout.LayoutParams(-1, -2));

        root.addView(prayerCard(td));
        root.addView(rosterComing(td));
        root.addView(rosterWeek(td));
    }

    /** The coming days as ruled lines of one sheet, tighter than the cards they replace. */
    View rosterComing(Calendar td) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(2), dp(14), 0);
        int[] s = nextShift(td);
        Calendar day = nextShiftDay(td);
        if (s == null) {
            TextView off = f(Loc.s(R.string.tc_off), F_BODY, MainActivity.TXT, true);
            off.setPadding(0, dp(10), 0, dp(10));
            c.addView(off);
            return c;
        }
        final long when = nextShiftAt(td);
        int wd = (day.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        LinearLayout r1 = new LinearLayout(a);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        r1.setPadding(0, dp(5), 0, dp(5));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(f(dayCap(day, td) + " · " + kindWord(s[0]) + " · " + a.hospName(s[1]),
                F_BODY, MainActivity.TXT, true));
        r1.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        r1.addView(clockRow(s));
        c.addView(r1);
        c.addView(a.rule());
        final TextView head = f("", F_MICRO, MainActivity.MUTED, false);
        head.setPadding(0, dp(1), 0, dp(1));
        c.addView(head);
        live(head, () -> countdown(s, day));
        c.addView(a.rule());
        c.addView(focusChips(s, day));
        Calendar tm = (Calendar) td.clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        List<int[]> w1 = work(tm);
        if (!w1.isEmpty()) {
            c.addView(rosterLine(Loc.s(R.string.tc_tomorrow), w1.get(0)));
            c.addView(a.rule());
        }
        for (int i = 2; i < 10; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> w = work(d);
            if (w.isEmpty()) continue;
            int wdn = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            c.addView(rosterLine(Loc.s(R.string.tod_after) + " · " + MainActivity.DAYS[wdn] + " "
                    + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)), w.get(0)));
            c.addView(a.rule());
            break;
        }
        return c;
    }

    View rosterLine(String cap, int[] s) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(2), 0, dp(2));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(f(cap, F_BODY, MainActivity.MUTED, false));
        col.addView(f(kindWord(s[0]) + " · " + a.hospName(s[1]), F_BODY, MainActivity.TXT, true));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(clockRow(s));
        return r;
    }

    /** The week as one ruled line of the sheet, the letter over the code in every cell. */
    View rosterWeek(Calendar td) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), 0, dp(14), 0);
        c.addView(weekLine(td));
        c.addView(a.rule());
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
        TextView v = f(t, F_BODY, MainActivity.MUTED, true);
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
        h.addView(f(Loc.s(R.string.pray_card_title), F_MICRO, MainActivity.MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(f(Loc.s(R.string.pray_city_cairo) + " · " + Loc.s(R.string.pray_method_eg), F_MICRO, MainActivity.MUTED, false));
        c.addView(h);
        String[] t = PrayerCache.day(a.sp, PrayerCache.key(td));
        if (t == null) {
            TextView n = f(Loc.s(R.string.pray_none), F_BODY, MainActivity.MUTED, false);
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
        row.setPadding(0, dp(6), 0, 0);
        for (int i = 0; i < t.length; i++) {
            // a slot the cache left empty is not a prayer he can read: drawing it leaves a blank box where the
            // coming prayer should be, which is the first thing he sees on the screen
            if (t[i] == null || t[i].trim().isEmpty()) continue;
            final int pi = i;
            boolean on = i == nx;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(2), dp(4), dp(2), dp(4));
            // every column sits in its own soft pill, and the coming prayer is the one filled with the accent
            if (UiKit.M.flat) col.setBackground(a.box(on ? UiKit.solid(MainActivity.CYAN) : UiKit.al(0x0C, MainActivity.TXT), 0, UiKit.M.radiusSmall));
            else if (on) col.setBackground(Glass.surface(14, MainActivity.CYAN, 1f));
            // the filled chip is the one he looks for, so its label takes the ink that reads on the fill itself
            // the filled chip takes the ink that reads on a solid fill only where the fill is solid; on a glass
            // theme the chip is a pale tint, and white ink on it left the coming prayer invisible
            int onInk = !on ? MainActivity.MUTED : UiKit.M.flat ? UiKit.inkOnSolid(UiKit.solid(MainActivity.CYAN)) : MainActivity.CYAN;
            TextView nm = f(Loc.s(Reminder.prayerName(i)), F_MICRO, on ? onInk : MainActivity.MUTED, true);
            nm.setGravity(Gravity.CENTER);
            nm.setMaxLines(1);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
            final String clock = "\u202A" + Extras.arDigits(t[i]) + "\u202C";
            TextView tm = f(clock, F_BODY, on ? onInk : MainActivity.TXT, true);
            tm.setGravity(Gravity.CENTER);
            tm.setMaxLines(1);
            if (android.os.Build.VERSION.SDK_INT >= 26)
                tm.setAutoSizeTextTypeUniformWithConfiguration(8, F_BODY, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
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
        TextView f = f(upd.length() == 0 ? Loc.s(R.string.pray_none) : Loc.f(R.string.pray_updated, fetched(upd)), F_MICRO, MainActivity.MUTED, false);
        f.setPadding(0, dp(4), 0, 0);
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

    // ---- direction C: the week is the object, and today is pulled out of it ----

    void buildWeek(LinearLayout root, Calendar td) {
        final PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), td);

        root.addView(headBlock(td, false));

        // the summary, one line of its own so the week below it owns the page
        LinearLayout sum = heroRow(g, 64, "");
        sum.setPadding(dp(4), dp(8), dp(4), dp(4));
        root.addView(sum);
        TextView split = f(splitLine(g), F_MICRO, MainActivity.MUTED, false);
        split.setPadding(dp(4), 0, dp(4), dp(8));
        root.addView(split, new LinearLayout.LayoutParams(-1, -2));
        View accent = new View(a);
        accent.setBackgroundColor(MainActivity.CYAN);
        root.addView(accent, new LinearLayout.LayoutParams(-1, dp(2)));

        root.addView(prayerCard(td));

        // the board: the week as one object, today raised out of the row
        LinearLayout board = new LinearLayout(a);
        board.setGravity(Gravity.BOTTOM);
        board.setPadding(dp(4), dp(10), dp(4), 0);
        for (int i = 0; i < 7; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            int wd = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            List<int[]> w = work(d);
            boolean today = i == 0;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            if (today) {
                col.setBackground(Glass.solidBox(10, UiKit.al(0x12, MainActivity.TXT), 0, 0));
                col.setPadding(dp(2), dp(10), dp(2), dp(10));
            } else {
                col.setPadding(dp(2), dp(4), dp(2), dp(4));
            }
            TextView letter = f(dayLetter(wd), F_MICRO, MainActivity.MUTED, false);
            letter.setGravity(Gravity.CENTER);
            col.addView(letter);
            TextView num = f(a.numLoc(d.get(Calendar.DAY_OF_MONTH)), today ? F_TITLE : F_BODY,
                    today ? MainActivity.TXT : MainActivity.MUTED, today);
            num.setGravity(Gravity.CENTER);
            col.addView(num);
            TextView code = f(w.isEmpty() ? "\u2014" : kindCode(w.get(0)[0]), F_BODY,
                    w.isEmpty() ? MainActivity.MUTED : MainActivity.TXT, true);
            code.setGravity(Gravity.CENTER);
            col.addView(code);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) lp.setMarginStart(dp(3));
            board.addView(col, lp);
        }
        root.addView(board);

        int[] s = nextShift(td);
        if (s == null) {
            TextView off = f(Loc.s(R.string.tc_off), F_TITLE, MainActivity.TXT, true);
            off.setPadding(dp(4), dp(12), dp(4), dp(12));
            root.addView(off);
            return;
        }
        final Calendar day = nextShiftDay(td);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(12), dp(4), 0);
        row.addView(f(kindWord(s[0]) + " \u00b7 " + a.hospName(s[1]), F_BODY, MainActivity.TXT, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(clockRow(s));
        root.addView(row);
        final TextView head = f("", F_MICRO, MainActivity.MUTED, false);
        head.setPadding(dp(4), dp(4), dp(4), 0);
        root.addView(head);
        live(head, () -> countdown(s, day));
        root.addView(focusChips(s, day));
        List<int[]> tm1 = work(tomorrow(td));
        if (!tm1.isEmpty()) root.addView(pad(dayLine2(Loc.s(R.string.tc_tomorrow), tm1.get(0))));
        View after = afterLine(td);
        if (after != null) root.addView(pad(after));
    }

    Calendar tomorrow(Calendar td) {
        Calendar tm = (Calendar) td.clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        return tm;
    }

    /** A day row where the caption sits above the shift, so a long Arabic day name never wraps mid-line. */
    View dayLine2(String cap, int[] s) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(8), 0, 0);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(f(cap, F_MICRO, MainActivity.MUTED, false));
        col.addView(f(kindWord(s[0]) + " \u00b7 " + a.hospName(s[1]), F_BODY, MainActivity.TXT, true));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(clockRow(s));
        return r;
    }

    /** The first shift after tomorrow inside the next ten days, drawn as one line. */
    View afterLine(Calendar td) {
        for (int i = 2; i < 10; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> w = work(d);
            if (w.isEmpty()) continue;
            int wdn = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            return dayLine2(Loc.s(R.string.tod_after) + " \u00b7 " + MainActivity.DAYS[wdn] + " "
                    + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)), w.get(0));
        }
        return null;
    }

    View pad(View v) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(4), 0, dp(4), 0);
        l.addView(v);
        return l;
    }

    // ---- direction D: one instrument panel, no section headers ----

    View hair() {
        View v = new View(a);
        v.setBackgroundColor(UiKit.al(0x18, MainActivity.TXT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        lp.topMargin = dp(9);
        lp.bottomMargin = dp(9);
        v.setLayoutParams(lp);
        return v;
    }

    /** One shift inside the panel: the line, how far off it is, and the chips that record it. */
    View shiftBlock(int[] sh, Calendar day, Calendar td) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        if (!MainActivity.key(day).equals(MainActivity.key(td))) c.addView(f(dayCap(day, td), F_MICRO, MainActivity.MUTED, false));
        LinearLayout line = new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.addView(f(kindWord(sh[0]) + " \u00b7 " + a.hospName(sh[1]), F_BODY, MainActivity.TXT, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        line.addView(clockRow(sh));
        c.addView(line);
        final TextView head = f("", F_MICRO, MainActivity.MUTED, false);
        head.setPadding(0, dp(4), 0, 0);
        c.addView(head);
        live(head, () -> countdown(sh, day));
        c.addView(focusChips(sh, day));
        return c;
    }

    /** "Your shift today" only when it is today; otherwise the day the shift actually falls on. */
    String dayCap(Calendar day, Calendar td) {
        if (MainActivity.key(day).equals(MainActivity.key(td))) return Loc.s(R.string.tc_today);
        int wd = (day.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        return MainActivity.DAYS[wd] + " " + MainActivity.ar(day.get(Calendar.DAY_OF_MONTH));
    }

    void buildPanel(LinearLayout root, Calendar td) {
        final PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), td);

        root.addView(headBlock(td, false));

        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Glass.solidBox(14, UiKit.al(0x0C, MainActivity.TXT), 0, 0));
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.topMargin = dp(10);
        panel.setLayoutParams(plp);

        panel.addView(heroRow(g, 58, ""));
        TextView split = f(splitLine(g), F_MICRO, MainActivity.MUTED, false);
        split.setPadding(0, dp(6), 0, 0);
        panel.addView(split, new LinearLayout.LayoutParams(-1, -2));

        panel.addView(hair());
        panel.addView(prayerStrip(td));

        // every shift of the day gets its own line and its own chips, a day with nothing on it says so instead of
        // leaving the panel silent, and a shift that belongs to another day carries the day it belongs to
        List<int[]> today = work(td);
        if (today.isEmpty()) {
            panel.addView(hair());
            TextView off = f(Loc.s(R.string.tc_off), F_BODY, MainActivity.TXT, true);
            off.setPadding(0, dp(4), 0, dp(4));
            panel.addView(off);
            int[] nx = nextShift(td);
            if (nx != null) panel.addView(shiftBlock(nx, nextShiftDay(td), td));
        } else {
            for (int[] sh : today) {
                panel.addView(hair());
                panel.addView(shiftBlock(sh, td, td));
            }
        }
        root.addView(panel);

        LinearLayout week = new LinearLayout(a);
        week.setOrientation(LinearLayout.VERTICAL);
        week.setPadding(dp(4), dp(8), dp(4), 0);
        week.addView(weekLine(td));
        root.addView(week);

        List<int[]> tm1 = work(tomorrow(td));
        if (!tm1.isEmpty()) root.addView(pad(dayLine2(Loc.s(R.string.tc_tomorrow), tm1.get(0))));
        View after = afterLine(td);
        if (after != null) root.addView(pad(after));
    }

    /** The prayer times as a flat row inside the panel: no card, no title, the next one in ink and semibold. */
    LinearLayout prayerStrip(Calendar td) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        String[] t = PrayerCache.day(a.sp, PrayerCache.key(td));
        if (t == null) {
            c.addView(f(Loc.s(R.string.pray_none), F_BODY, MainActivity.MUTED, false));
            return c;
        }
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        boolean isToday = MainActivity.key(td).equals(MainActivity.key(a.today()));
        int nx = isToday ? Prayer.next(t, nowMin) : -1;
        LinearLayout row = new LinearLayout(a);
        for (int i = 0; i < t.length; i++) {
            final int pi = i;
            boolean on = i == nx;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(0, dp(4), 0, dp(4));
            TextView nm = f(Loc.s(Reminder.prayerName(i)), F_MICRO, on ? MainActivity.TXT : MainActivity.MUTED, on);
            nm.setGravity(Gravity.CENTER);
            nm.setMaxLines(1);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
            final String clock = "\u202A" + Extras.arDigits(t[i]) + "\u202C";
            TextView tm = f(clock, F_BODY, on ? MainActivity.TXT : MainActivity.MUTED, on);
            tm.setGravity(Gravity.CENTER);
            tm.setMaxLines(1);
            // the strip is flat and has no card to give the time room: it shrinks its own text instead of clipping
            if (android.os.Build.VERSION.SDK_INT >= 26)
                tm.setAutoSizeTextTypeUniformWithConfiguration(8, F_BODY, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            col.addView(nm);
            col.addView(tm);
            col.setContentDescription(Loc.s(Reminder.prayerName(i)) + " " + clock);
            col.setOnClickListener(v -> prayerAlert(pi));
            a.pressFx(col);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
            cp.setMargins(dp(1), 0, dp(1), 0);
            row.addView(col, cp);
        }
        c.addView(row);
        String upd = a.sp.getString(PrayerCache.K_UPDATED, "");
        TextView updLine = f(Loc.s(R.string.pray_city_cairo) + " \u00b7 " + Loc.s(R.string.pray_method_eg) + "  \u00b7  "
                + (upd.length() == 0 ? Loc.s(R.string.pray_none) : Loc.f(R.string.pray_updated, fetched(upd))),
                F_MICRO, MainActivity.MUTED, false);
        updLine.setPadding(0, dp(6), 0, 0);
        c.addView(updLine);
        return c;
    }
}
