package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Totals for one period of the roster currently shown (actual or wishes): hours, per-hospital hours, attendance counts.
 * A shift marked إجازة counts the hours of the shift it replaced toward the total but not as hours worked in a
 * hospital; a leave day with no shift counts one shift at that hospital, which is its unit. A shift marked غياب keeps its scheduled hours in "planned" and adds nothing to "done".
 */
final class PeriodAgg {
    /** Counts per status, in ShiftStore.ST_BIT order: early, late, deduct, left fine, leave, absent. */
    final int[] stc = new int[6];
    final List<String> ded = new ArrayList<>();
    /** The day each deduction belongs to, beside its line: a deduction he can read is a day he can open. */
    final List<String> dedKeys = new ArrayList<>();
    double done, planned;
    final double[] hh = new double[DataLayer.MAX_IDS], hd = new double[DataLayer.MAX_IDS];
    int cnt, workedCnt, leaveCnt, absentCnt;
    /** Shifts per hospital, counted the same way as cnt: leave taken on a shift still belongs to its hospital. */
    final int[] hc = new int[DataLayer.MAX_IDS];
    /** Shifts whose day is today or earlier. The rest are still ahead of him. */
    int pastCnt;
    /**
     * Shifts he has actually been in: worked, and their day has come. workedCnt counts every shift that is not a
     * leave or an absence, including the ones still ahead, so it is not the number to put beside "attended".
     */
    int workedPast;
    /**
     * The same figures in shift units, which is the only unit a target is compared in: every entry's hours over
     * that hospital's own unit, so an X is two units at a twelve-hour hospital and one and a third at an
     * eighteen-hour one. `hu` is every entry at that hospital; `huPast` is the ones worked on days that have come.
     */
    final double[] hu = new double[DataLayer.MAX_IDS], huPast = new double[DataLayer.MAX_IDS];
    /**
     * Deducted leave, in that hospital's units: a leave day marked «تتخصم من التارجت» does not count toward the
     * target, while the day itself still sits in the roster. It is never attendance.
     */
    final double[] huDeducted = new double[DataLayer.MAX_IDS];
    /** The same leave as calendar days: an X taken as leave is two units and one day, and the note names days. */
    final int[] deductedDays = new int[DataLayer.MAX_IDS];
    /**
     * Leave and absence in that record's own units, per hospital, so the Today card can spell the roster out as
     * attended, leave, absence and what is left. Leave is a rostered shift marked إجازة - a leave day that sits on an
     * Off day belongs to no hospital and is in neither array. Both are part of hu already; these are the split.
     */
    final double[] huLeave = new double[DataLayer.MAX_IDS], huAbsent = new double[DataLayer.MAX_IDS];
    /**
     * How much of the period's calendar has gone, 0 to 1: the days up to and including today over all its days.
     * It lives here so the ring on Today and the stats tab cannot disagree about it.
     */
    double elapsed;
    /** Hours per week of the period, first week = the week that holds the first day. */
    final double[] week = new double[7];
    /**
     * What he has worked per week, in each record's own units, on shifts that have begun: the figure the weekly chart
     * draws. It used to add one per shift entry, so a six-hour X and a twelve-hour A both counted one and the chart
     * was not in units at all. Leave and absence add nothing, and a shift still ahead today adds nothing until it
     * begins. Indexed by week, then by the hospital or track the shift belongs to, because two records' units are
     * never added together (his decision, 23 Dec).
     */
    final double[][] wkPast = new double[7][DataLayer.MAX_IDS];
    int weeks;

    /** The statuses a day carries, counted the same way wherever the entry is handled. */
    private static void countStatus(PeriodAgg g, MainActivity a, int st) {
        if (a.reqMode || !ShiftStore.any(st)) return;
        // one shift, one status: the same rule the day sheet and the export use, so the chips add up to the shifts
        int q = ShiftStore.statusOf(st);
        if (q >= 0) g.stc[q]++;
    }

    /**
     * The clock the begun rule reads. It is a seam for the tests and nothing else: a card that counts only begun
     * shifts can then be checked on either side of a shift's start at any hour, instead of passing between 08:00 and
     * midnight and failing every nightly run. The app never sets it, and zero means the real clock.
     */
    static long NOW = 0;
    static long now() { return NOW != 0 ? NOW : System.currentTimeMillis(); }

    static PeriodAgg of(MainActivity a, Calendar ps, Calendar pe, Calendar td) { return of(a, ps, pe, td, false); }

    static PeriodAgg of(MainActivity a, Calendar ps, Calendar pe, Calendar td, boolean allHospitals) {
        return of(a, ps, pe, td, allHospitals, now());
    }

    /**
     * True once this day's shift of that kind has begun: an earlier day is begun by definition, today only once the
     * clock has reached the shift's own start. One rule, used by the rings, the weekly bars and the streak, so a
     * shift still ahead of him today is not counted anywhere as work he has done.
     */
    static boolean dayBegun(Calendar day, int kind, Calendar todayNoon, long now) {
        if (day.after(todayNoon)) return false;
        if (day.before(todayNoon)) return true;
        return begunBy(day, kind, now);
    }

    /** True once the clock has reached this kind's own start time on that day. */
    static boolean begunBy(Calendar day, int kind, long now) {
        Calendar s = (Calendar) day.clone();
        int sm = ShiftStore.START_MIN[Math.max(0, Math.min(ShiftStore.START_MIN.length - 1, kind))];
        s.set(Calendar.HOUR_OF_DAY, sm / 60);
        s.set(Calendar.MINUTE, sm % 60);
        s.set(Calendar.SECOND, 0);
        s.set(Calendar.MILLISECOND, 0);
        return s.getTimeInMillis() <= now;
    }

    /**
     * As above, reading every record whatever roster it is on. The screen must not: it draws one roster, and a
     * hospital of another one is not on it. The export sheet must, because it draws a roster the phone is not on,
     * and a day read through the active roster left the other roster's shifts out of its cards as well as its grid.
     */
    /**
     * The same aggregation over one layer: "r_" is the plan he wrote, "d_" the roster he is living. A picture of the
     * plan that counts the actual shifts is two rosters on one page (Gemini, 90).
     */
    static PeriodAgg of(MainActivity a, Calendar ps, Calendar pe, Calendar td, String pf) {
        return of(a, ps, pe, td, false, now(), pf);
    }

    static PeriodAgg of(MainActivity a, Calendar ps, Calendar pe, Calendar td, boolean allHospitals, long now) {
        return of(a, ps, pe, td, allHospitals, now, null);
    }

    static PeriodAgg of(MainActivity a, Calendar ps, Calendar pe, Calendar td, boolean allHospitals, long now, String pf) {
        PeriodAgg g = new PeriodAgg();
        // One period, one set of lengths, and from the screen's own prefs rather than from the shared static. The
        // reminder's refreshAll runs on its own thread and calls applyTimes with a prefs instance of its own, which
        // rewrites KIND_HOURS while a count is running: one leave day on a day shift read 2.0 instead of 1.0 because
        // the day shift's length was read as twenty-four hours. Reading the lengths here, once, from the same prefs
        // this screen reads everything else from, means no other thread can change what a count is counting. The
        // units are read once for the same reason.
        final int[] hoursOf = new int[ShiftTimes.HOURS_DEF.length];
        for (int hk = 0; hk < hoursOf.length; hk++) hoursOf[hk] = ShiftTimes.hoursFrom(a.sp, hk);
        final int[] unitOf = new int[DataLayer.MAX_IDS];
        for (int hh0 = 0; hh0 < DataLayer.MAX_IDS; hh0++) unitOf[hh0] = a.unitOf(hh0);
        int lead = (ps.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        // noon: a DST night must not repeat or skip a day. The bound is the day, not the instant the period ends,
        // or the last day of the period falls outside the loop
        Calendar c = DataLayer.dayCursor(ps), last = DataLayer.dayCursor(pe), todayNoon = DataLayer.dayCursor(td);
        int di = 0, days = 0, daysPast = 0;
        final int[] lastDeducted = new int[DataLayer.MAX_IDS];   // day index + 1, so two shifts on one day are one day
        while (!c.after(last)) {
            String k = MainActivity.key(c);
            int wk = Math.min(6, (di + lead) / 7);
            g.weeks = Math.max(g.weeks, wk + 1);
            for (int[] s : allHospitals ? a.allShiftsOn(k) : pf == null ? a.shiftsOn(k) : a.shiftsOnL(pf, k)) {
                int st = s.length > 2 ? s[2] : 0;
                // an off day is not a shift: it used to add one to cnt, so this card said 31 shifts while the
                // stats card said 29 for the same month. Leave on an off day still counts as leave below.
                if (ShiftStore.off(s[0]) && !ShiftStore.isLeave(st)) continue;
                int h = hoursOf[s[0]];
                boolean past = !c.after(todayNoon);
                // attended means the shift has begun, not that its day has come: today's evening shift used to be
                // counted as attended all morning (his rule, 22 Dec). Earlier days are begun by definition.
                boolean begun = dayBegun(c, s[0], todayNoon, now);
                if (ShiftStore.isLeave(st)) {
                    // the same rule leaveHours states, read from the lengths this walk began with
                    int lh = ShiftStore.off(s[0]) ? unitOf[s[1]] : hoursOf[s[0]];
                    double lu = DataLayer.unitsOf(lh, unitOf[s[1]]);
                    g.planned += lh; g.week[wk] += lh; g.cnt++; g.leaveCnt++;
                    // a shift taken as leave still counts toward that hospital, which is the only target left;
                    // a plain leave day belongs to no hospital, so it adds to the period only
                    if (!ShiftStore.off(s[0])) { g.hh[s[1]] += lh; g.hc[s[1]]++; g.hu[s[1]] += lu; g.huLeave[s[1]] += lu; }
                    // a deducted leave does not count toward the target; one that counts leaves it alone
                    if (!ShiftStore.off(s[0]) && ShiftStore.leaveDeducted(s)) {
                        g.huDeducted[s[1]] += lu;
                        if (lastDeducted[s[1]] != di + 1) { g.deductedDays[s[1]]++; lastDeducted[s[1]] = di + 1; }
                    }
                    if (past) g.pastCnt++;
                    // the attendance log counts a shift taken as leave too: it was skipped here, so the log said
                    // no leave while the line above it said two
                    countStatus(g, a, st);
                    continue;
                }
                g.planned += h; g.hh[s[1]] += h; g.cnt++; g.hc[s[1]]++; g.week[wk] += h;
                double u = DataLayer.unitsOf(h, unitOf[s[1]]);
                g.hu[s[1]] += u;
                if (past) g.pastCnt++;
                if (ShiftStore.isAbsent(st)) {
                    g.absentCnt++; g.huAbsent[s[1]] += u;
                } else {
                    g.workedCnt++;
                    if (begun) { g.workedPast++; g.huPast[s[1]] += u; }
                    // the weekly bars count the units he has worked, in that record's own unit: a six-hour X is half a
                    // twelve-hour unit, not one, and today's shift joins them when it begins, not at midnight
                    if (begun) g.wkPast[wk][s[1]] += u;
                    if (begun) { g.done += h; g.hd[s[1]] += h; }
                }
                countStatus(g, a, st);
                if (!a.reqMode && ShiftStore.any(st)) {
                    if (ShiftStore.has(st, ShiftStore.ST_DEDUCT)) {
                        String nt0 = a.note(k, s);
                        g.ded.add(MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)] + (nt0.length() > 0 ? ": " + nt0 : ""));
                        // the key travels with the line: the day it names is the day it opens, with no lookup that
                        // could pick another deduction on the same date
                        g.dedKeys.add(k);
                    }
                }
            }
            days++;
            if (!c.after(todayNoon)) daysPast++;
            c.add(Calendar.DAY_OF_MONTH, 1); di++;
        }
        g.elapsed = days == 0 ? 0 : (double) daysPast / days;
        return g;
    }
}
