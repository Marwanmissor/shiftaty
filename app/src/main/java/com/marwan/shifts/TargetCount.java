package com.marwan.shifts;

/**
 * A target in shifts, held exactly as he typed it (pure logic, unit tested).
 *
 * The target used to be stored as hours and turned back into shifts through the hospital's unit, so a change of
 * unit had to rewrite one of the two: the sheet kept the hours and moved his 17 to 8.5, the Settings page kept the
 * 17 and moved the hours. The count is now the stored value and the unit never touches it. It is a fraction, not a
 * double, so a count carried over from an old hours value (200 hours at 12 is 50/3) keeps every digit it had and
 * prints exactly what the screens printed before.
 */
final class TargetCount {
    /** A month cannot hold more shifts than a person can work: fifty is the ceiling, and a count above it is refused. */
    static final long MAX = 50;
    static final TargetCount NONE = new TargetCount(0, 1);

    final long num, den;

    private TargetCount(long num, long den) {
        long g = gcd(Math.abs(num), den);
        this.num = g == 0 ? 0 : num / g;
        this.den = g == 0 ? 1 : den / g;
    }

    private static long gcd(long a, long b) { while (b != 0) { long t = a % b; a = b; b = t; } return a; }

    /** The count, kept at most at MAX and never below zero. */
    private static TargetCount bounded(long num, long den) {
        if (num <= 0 || den <= 0) return NONE;
        if (num > MAX * den) return new TargetCount(MAX, 1);
        return new TargetCount(num, den);
    }

    /** Two counts added, for a place that keeps one target on the hospital and one on each of its tracks. */
    TargetCount plus(TargetCount o) { return o == null ? this : bounded(num * o.den + o.num * den, den * o.den); }

    static TargetCount of(long num, long den) { return bounded(num, den); }

    /** An older target stored in hours, as the count it showed at that hospital's unit: 204 h at 12 is 17. */
    static TargetCount ofHours(long hours, int unit) { return unit <= 0 ? NONE : bounded(hours, unit); }

    /**
     * What he typed: Arabic-Indic or Persian digits, the Arabic decimal mark «٫», a comma or a point, spaces and the
     * Arabic thousands mark ignored. An empty field is no target. Anything else is null, so a half-typed or wrong
     * value never silently becomes zero the way the Settings box once saved «٨٫٥» as no target at all.
     */
    static TargetCount parse(String typed) { return parse(typed, MAX); }

    /**
     * The same parse with a ceiling of its own: a year's leave balance is days, not a month's shifts, so the fifty
     * that bounds a target refused a nurse with sixty days and refused the number he actually has (the second review).
     */
    static TargetCount parse(String typed, long max) { return parse(typed, max, false); }

    /**
     * The same parse with zero allowed: a year's leave balance is cleared by typing 0, and zero is a real answer there.
     * A month's target still refuses it, because a target of nothing is not a target he could have meant.
     */
    static TargetCount parseAllowZero(String typed, long max) { return parse(typed, max, true); }

    private static TargetCount parse(String typed, long max, boolean allowZero) {
        if (typed == null) return null;
        StringBuilder b = new StringBuilder();
        for (char ch : typed.trim().toCharArray()) {
            if (ch >= '0' && ch <= '9') b.append(ch);
            else if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + ch - '\u0660'));
            else if (ch >= '\u06F0' && ch <= '\u06F9') b.append((char) ('0' + ch - '\u06F0'));
            else if (ch == '\u066B' || ch == ',' || ch == '.') b.append('.');
            else if (ch == '\u066C' || ch == ' ' || ch == '\u00A0') continue;
            else return null;
        }
        String s = b.toString();
        if (s.isEmpty()) return NONE;
        int dot = s.indexOf('.');
        if (dot != s.lastIndexOf('.') || s.equals(".")) return null;
        String whole = dot < 0 ? s : s.substring(0, dot), frac = dot < 0 ? "" : s.substring(dot + 1);
        // a count that cannot be a month's target is refused, not clamped: the field says why, and nothing is
        // stored. Above fifty, or at or below zero, is not a target he could have meant (his rule, 21 Dec)
        if (whole.length() > 9 || frac.length() > 9) return null;
        long den = 1;
        for (int i = 0; i < frac.length(); i++) den *= 10;
        long num = (whole.isEmpty() ? 0 : Long.parseLong(whole)) * den + (frac.isEmpty() ? 0 : Long.parseLong(frac));
        if (allowZero ? (num < 0 || num > max * den) : (num <= 0 || num > max * den)) return null;
        return new TargetCount(num, den);
    }

    /** The stored form, «17/1» or «50/3»: exact, and readable in a backup file. */
    String store() { return num + "/" + den; }

    /** The stored form back; anything malformed is no target rather than a crash on start. */
    static TargetCount fromStore(String s) {
        if (s == null) return NONE;
        int slash = s.indexOf('/');
        if (slash <= 0 || slash != s.lastIndexOf('/')) return NONE;
        try {
            return bounded(Long.parseLong(s.substring(0, slash)), Long.parseLong(s.substring(slash + 1)));
        } catch (NumberFormatException e) { return NONE; }
    }

    static boolean validStore(String s) { return s != null && s.matches("\\d{1,9}/[1-9]\\d{0,9}"); }

    boolean isSet() { return num > 0; }

    double value() { return (double) num / den; }

    @Override public boolean equals(Object o) {
        return o instanceof TargetCount && ((TargetCount) o).num == num && ((TargetCount) o).den == den;
    }

    @Override public int hashCode() { return (int) (num * 31 + den); }

    @Override public String toString() { return store(); }
}
