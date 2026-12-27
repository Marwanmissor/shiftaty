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
    /** Leave and absence inside that roster, in the same units: they are part of the roster, not of the attended. */
    final double leave, absent;
    final TargetCount target;
    /**
     * Leave he has to make up, in units. It is not attendance and it does not leave the roster: it comes off what
     * the target expects, which is the whole point of the two options on a leave day.
     */
    final double deducted;

    Attendance(double attended, double roster, TargetCount target) { this(attended, roster, target, 0, 0, 0); }

    Attendance(double attended, double roster, TargetCount target, double deducted) { this(attended, roster, target, deducted, 0, 0); }

    Attendance(double attended, double roster, TargetCount target, double deducted, double leave, double absent) {
        this.attended = Math.max(0, attended);
        this.roster = Math.max(0, roster);
        this.target = target == null ? TargetCount.NONE : target;
        this.deducted = Math.max(0, deducted);
        this.leave = Math.max(0, leave);
        this.absent = Math.max(0, absent);
    }

    /**
     * What is left of the roster that is neither attended, nor leave, nor absence. It is the same four figures read
     * as a sum, not a fifth count: the card spells the roster out so a leave day does not look like a shift he is
     * short, and this is the remainder that does the spelling.
     */
    double rest() { return Math.max(0, roster - attended - leave - absent); }

    /** One hospital's figures out of a period's totals. */
    /**
     * One record's attendance: that record alone, against that record's own target.
     *
     * A hospital that keeps a second track used to be summed with it - the hospital's shifts plus the track's, against
     * the two targets added together, so ten on the hospital and six on the track read 16 of 16. His decision of
     * 23 Dec is that the two count apart: the hospital answers 10 of 10 and the track 6 of 6. Every screen that shows
     * a count reads this, so Today, Insights, the calendar and the PDF cannot disagree about it.
     */
    static Attendance of(DataLayer d, PeriodAgg g, int h) {
        return new Attendance(g.huPast[h], g.hu[h], d.target(h), g.huDeducted[h], g.huLeave[h], g.huAbsent[h]);
    }

    /**
     * The make-up this hospital owes, at the rule he chose on 21 Dec (rule S): what was deducted, capped by what the
     * target still needs after the rest of the roster is counted. A deduction the other shifts already cover is not
     * a make-up, and one that is not covered is owed in full.
     */
    double makeup() {
        if (deducted <= EPS) return 0;
        double need = target.isSet() ? Math.max(0, target.value() - (roster - deducted)) : deducted;
        return Math.min(deducted, need);
    }

    boolean hasRoster() { return roster > EPS; }

    /**
     * The shifts that count towards the target: attended and leave together. His decision of 27 December, on his own
     * screen: Sednaoui read «حضرت ٩ · إجازة ٣ · باقي ٣ من ١٥» with the ring at 60%. The remaining line already counted
     * the leave (9+3=12, three left), so the ring was the only place that did not - his rule is that if leave is not
     * deducted from the target, it counts in this counter as though he attended it.
     */
    double counted() { return attended + leave; }

    /**
     * The ring's number and every percentage that follows it: the shifts that count, against the target, and against
     * the roster when no target is set. One function, so the ring, the calendar's ratio and the insights line cannot
     * disagree about the same figures.
     */
    int percent() {
        return roster > EPS ? (int) Math.round(100.0 * Math.min(counted(), roster) / roster) : 0;
    }

    /** 1 the roster carries more than the target, 0 exactly the target, -1 fewer. Only asked when a target is set. */
    /**
     * What the target expects. A leave he has to make up does not come off it: the day is still owed, so it stays in
     * the shortfall - target 17 with a roster of 15 and one deducted leave is two short, not one.
     */
    double expects() { return Math.max(0, target.value()); }

    int coverage() {
        double d = roster - expects();
        return d > EPS ? 1 : d < -EPS ? -1 : 0;
    }

    /** How far the roster is from the target, in shifts, always positive: the size of the surplus or shortfall. */
    double gap() { return Math.abs(roster - expects()); }
}
