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
    double done, planned;
    final double[] hh = new double[10], hd = new double[10];
    int cnt, workedCnt, leaveCnt, absentCnt;
    /** Shifts per hospital, counted the same way as cnt: leave taken on a shift still belongs to its hospital. */
    final int[] hc = new int[10];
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
    final double[] hu = new double[10], huPast = new double[10];
    /** Units worked on days that have come, added up over the hospitals; only meaningful when they share a unit. */
    double workedPastUnits;
    /** Units of every entry in the period, added up over the hospitals, a leave day with no hospital included. */
    double units;
    /** Hours the period's leave entries add: each one's own hours, never a flat twelve. */
    double leaveHours;
    /**
     * How much of the period's calendar has gone, 0 to 1: the days up to and including today over all its days.
     * It lives here so the ring on Today and the stats tab cannot disagree about it.
     */
    double elapsed;
    /** Hours per week of the period, first week = the week that holds the first day. */
    final double[] week = new double[7];
    /**
     * The same weeks, counting only hours actually worked: leave and absence are out. This is the number the
     * weekly limit is about, and the only one the week chart shows, so the chart and the warning agree.
     */
    final double[] wkWork = new double[7];
    /**
     * The same weeks over the days that have come. The chart draws this one: a week still ahead is not work he
     * has done, and a bar that counts it reads as though the week had already been worked. The weekly limit keeps
     * reading the scheduled figure, because a limit is about what he is down to work, not what he has finished.
     */
    final double[] wkWorkPast = new double[7];
    int weeks;

    /** The statuses a day carries, counted the same way wherever the entry is handled. */
    private static void countStatus(PeriodAgg g, MainActivity a, int st) {
        if (a.reqMode || !ShiftStore.any(st)) return;
        for (int q = 0; q < ShiftStore.ST_BIT.length; q++) if (ShiftStore.has(st, ShiftStore.ST_BIT[q])) g.stc[q]++;
    }

    static PeriodAgg of(MainActivity a, Calendar ps, Calendar pe, Calendar td) {
        PeriodAgg g = new PeriodAgg();
        int lead = (ps.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        Calendar c = (Calendar) ps.clone();
        int di = 0, days = 0, daysPast = 0;
        while (!c.after(pe)) {
            String k = MainActivity.key(c);
            int wk = Math.min(6, (di + lead) / 7);
            g.weeks = Math.max(g.weeks, wk + 1);
            for (int[] s : a.shiftsOn(k)) {
                int st = s.length > 2 ? s[2] : 0;
                if (s[0] == 4) {
                    int lh = a.leaveHours(s[0], s[1]);
                    g.planned += lh; g.week[wk] += lh; g.leaveHours += lh; g.units += DataLayer.unitsOf(lh, a.unitOf(s[1]));
                    g.cnt++; g.leaveCnt++;
                    // a leave day is on the roster and counts toward the target, but nobody attended it
                    if (!c.after(td)) g.pastCnt++;
                    countStatus(g, a, st);
                    continue;
                }
                // an off day is not a shift: it used to add one to cnt, so this card said 31 shifts while the
                // stats card said 29 for the same month. Leave on an off day still counts as leave below.
                if (ShiftStore.off(s[0]) && !ShiftStore.isLeave(st)) continue;
                int h = MainActivity.KIND_HOURS[s[0]];
                boolean past = !c.after(td);
                if (ShiftStore.isLeave(st)) {
                    int lh = a.leaveHours(s[0], s[1]);
                    double lu = DataLayer.unitsOf(lh, a.unitOf(s[1]));
                    g.planned += lh; g.week[wk] += lh; g.leaveHours += lh; g.units += lu; g.cnt++; g.leaveCnt++;
                    // a shift taken as leave still counts toward that hospital, which is the only target left;
                    // a plain leave day belongs to no hospital, so it adds to the period only
                    if (!ShiftStore.off(s[0])) { g.hh[s[1]] += lh; g.hc[s[1]]++; g.hu[s[1]] += lu; }
                    if (past) g.pastCnt++;
                    // the attendance log counts a shift taken as leave too: it was skipped here, so the log said
                    // no leave while the line above it said two
                    countStatus(g, a, st);
                    continue;
                }
                g.planned += h; g.hh[s[1]] += h; g.cnt++; g.hc[s[1]]++; g.week[wk] += h;
                double u = DataLayer.unitsOf(h, a.unitOf(s[1]));
                g.units += u; g.hu[s[1]] += u;
                if (past) g.pastCnt++;
                if (ShiftStore.isAbsent(st)) {
                    g.absentCnt++;
                } else {
                    g.workedCnt++;
                    if (past) { g.workedPast++; g.workedPastUnits += u; g.huPast[s[1]] += u; }
                    g.wkWork[wk] += h;
                    if (past) { g.wkWorkPast[wk] += h; g.done += h; g.hd[s[1]] += h; }
                }
                countStatus(g, a, st);
                if (!a.reqMode && ShiftStore.any(st)) {
                    if (ShiftStore.has(st, ShiftStore.ST_DEDUCT)) {
                        String nt0 = a.note(k, s);
                        g.ded.add(MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)] + (nt0.length() > 0 ? ": " + nt0 : ""));
                    }
                }
            }
            days++;
            if (!c.after(td)) daysPast++;
            c.add(Calendar.DAY_OF_MONTH, 1); di++;
        }
        g.elapsed = days == 0 ? 0 : (double) daysPast / days;
        return g;
    }
}
