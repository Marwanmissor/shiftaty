package com.marwan.shifts;

/**
 * The two separate questions every progress line answers, for one hospital in one period (pure logic, unit tested).
 *
 * Attendance: of the shifts in the roster, how many count toward completion (attended + counted leave).
 * Coverage: does the effective roster (roster minus deducted leave) carry the target.
 * Both figures are in that hospital's own shift units, so two hospitals are never added together.
 */
final class Attendance {
    /** Roster units at or above the target within this tolerance count as covering it: units come from hours. */
    private static final double EPS = 1e-6;

    final double attended, roster;
    /** Leave and absence inside that roster, in the same units: they are part of the roster, not of the attended. */
    final double leave, absent;
    final TargetCount target;
    /**
     * Leave he has to make up, in units. It is neither counted toward completion nor toward target coverage.
     */
    final double deducted;

    Attendance(double attended, double roster, TargetCount target) { this(attended, roster, target, 0, 0, 0); }

    Attendance(double attended, double roster, TargetCount target, double deducted) { this(attended, roster, target, deducted, 0, 0); }

    Attendance(double attended, double roster, TargetCount target, double deducted, double leave, double absent) {
        this.attended = Math.max(0, attended);
        this.roster = Math.max(0, roster);
        this.target = target == null ? TargetCount.NONE : target;
        this.deducted = Math.max(0, Math.min(this.roster, deducted));
        this.leave = Math.max(0, leave);
        this.absent = Math.max(0, absent);
    }

    /** What is left of the roster that is neither attended, nor leave, nor absence. */
    double rest() { return Math.max(0, roster - attended - leave - absent); }

    /** One record's attendance: that record alone, against that record's own target. */
    static Attendance of(DataLayer d, PeriodAgg g, int h) {
        return new Attendance(g.huPast[h], g.hu[h], d.target(h), g.huDeducted[h], g.huLeave[h], g.huAbsent[h]);
    }

    /**
     * The effective roster that counts toward the monthly target: deducted leave does not cover the target.
     */
    double effectiveRoster() { return Math.max(0, roster - deducted); }

    /**
     * The make-up this hospital owes: what was deducted, capped by what the target still needs
     * after the rest of the roster is counted.
     */
    double makeup() {
        if (deducted <= EPS) return 0;
        double need = target.isSet() ? Math.max(0, target.value() - effectiveRoster()) : deducted;
        return Math.min(deducted, need);
    }

    boolean hasRoster() { return roster > EPS; }

    /**
     * The shifts that count toward completion: attended plus non-deducted leave only.
     * Deducted leave must be made up, so it never inflates the ring or progress percentage.
     */
    double counted() { return attended + Math.max(0, leave - deducted); }

    /** The ring's percentage, 0..100. */
    int percent() {
        return roster > EPS ? (int) Math.round(100.0 * Math.min(counted(), roster) / roster) : 0;
    }

    /** What the target expects. A deducted leave stays owed, so it stays in the shortfall. */
    double expects() { return Math.max(0, target.value()); }

    /** 1 effective roster exceeds target, 0 exact match, -1 short. Only meaningful when target.isSet(). */
    int coverage() {
        double d = effectiveRoster() - expects();
        return d > EPS ? 1 : d < -EPS ? -1 : 0;
    }

    /** How far the effective roster is from the target, in shifts, always positive. */
    double gap() { return Math.abs(effectiveRoster() - expects()); }
}
