package com.marwan.shifts;

/**
 * The two separate questions every progress line answers, for one hospital in one period (pure logic, unit tested).
 *
 * Attendance: of the shifts in the roster, how many has he attended. The roster is every rostered shift of the
 * period, including the ones still ahead and the ones marked leave or absence; attended is only the ones he worked
 * on days that have come. Coverage: does the roster carry the target. It is a property of the schedule and never
 * says the target was met by attendance, and nothing here is a count of what is left to work.
 *
 * Both figures are in that hospital's own shift units, so two hospitals are never added together.
 */
final class Attendance {
    /** Roster units at or above the target within this tolerance count as covering it: units come from hours. */
    private static final double EPS = 1e-6;

    final double attended, roster;
    final TargetCount target;

    Attendance(double attended, double roster, TargetCount target) {
        this.attended = Math.max(0, attended);
        this.roster = Math.max(0, roster);
        this.target = target == null ? TargetCount.NONE : target;
    }

    /** One hospital's figures out of a period's totals. */
    /**
     * One place's attendance: the hospital record and every track under it, against the place's own target. Every
     * screen that shows a hospital's count reads this, so Today, Insights, the calendar and the PDF cannot disagree
     * with the shared text about a hospital that keeps a second track.
     */
    static Attendance of(DataLayer d, PeriodAgg g, int h) {
        double roster = g.hu[h], attended = g.huPast[h];
        for (int t : d.tracksOf(h)) { roster += g.hu[t]; attended += g.huPast[t]; }
        return new Attendance(attended, roster, d.placeTarget(h));
    }

    boolean hasRoster() { return roster > EPS; }

    /** Attended over roster as a whole percent; an empty roster has no percentage (never a division by zero). */
    int percent() { return hasRoster() ? (int) Math.round(100.0 * Math.min(attended, roster) / roster) : 0; }

    /** 1 the roster carries more than the target, 0 exactly the target, -1 fewer. Only asked when a target is set. */
    int coverage() {
        double d = roster - target.value();
        return d > EPS ? 1 : d < -EPS ? -1 : 0;
    }

    /** How far the roster is from the target, in shifts, always positive: the size of the surplus or shortfall. */
    double gap() { return Math.abs(roster - target.value()); }
}
