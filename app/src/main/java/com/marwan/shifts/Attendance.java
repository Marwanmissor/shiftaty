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
    /**
     * Leave he has to make up, in units. It is not attendance and it does not leave the roster: it comes off what
     * the target expects, which is the whole point of the two options on a leave day.
     */
    final double deducted;

    Attendance(double attended, double roster, TargetCount target) { this(attended, roster, target, 0); }

    Attendance(double attended, double roster, TargetCount target, double deducted) {
        this.attended = Math.max(0, attended);
        this.roster = Math.max(0, roster);
        this.target = target == null ? TargetCount.NONE : target;
        this.deducted = Math.max(0, deducted);
    }

    /** One hospital's figures out of a period's totals. */
    /**
     * One place's attendance: the hospital record and every track under it, against the place's own target. Every
     * screen that shows a hospital's count reads this, so Today, Insights, the calendar and the PDF cannot disagree
     * with the shared text about a hospital that keeps a second track.
     */
    static Attendance of(DataLayer d, PeriodAgg g, int h) {
        double roster = g.hu[h], attended = g.huPast[h], deducted = g.huDeducted[h];
        for (int t : d.tracksOf(h)) { roster += g.hu[t]; attended += g.huPast[t]; deducted += g.huDeducted[t]; }
        return new Attendance(attended, roster, d.placeTarget(h), deducted);
    }

    boolean hasRoster() { return roster > EPS; }

    /** Attended over roster as a whole percent; an empty roster has no percentage (never a division by zero). */
    int percent() { return hasRoster() ? (int) Math.round(100.0 * Math.min(attended, roster) / roster) : 0; }

    /** 1 the roster carries more than the target, 0 exactly the target, -1 fewer. Only asked when a target is set. */
    /** What the target expects once the leave he has to make up is taken off it. */
    double expects() { return Math.max(0, target.value() - deducted); }

    int coverage() {
        double d = roster - expects();
        return d > EPS ? 1 : d < -EPS ? -1 : 0;
    }

    /** How far the roster is from the target, in shifts, always positive: the size of the surplus or shortfall. */
    double gap() { return Math.abs(roster - expects()); }
}
