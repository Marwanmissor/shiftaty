package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/**
 * Pure rules for a team month. No Android types here, so every rule can be tested on the plain JVM.
 * Working codes are D, N, X, A, B. OFF and LV are absences. X is a full shift that counts as one for
 * every rule that counts shifts, and it covers both D and N needs.
 */
public class TeamRules {

    public static final String DOUBLE = "DOUBLE";
    public static final String REST = "REST";
    public static final String ON_OFF = "ON_OFF";
    public static final String GAP = "GAP";
    public static final String OVER = "OVER";

    private static final List<String> WORKING = Arrays.asList("D", "N", "X", "A", "B");

    /** One problem found in a month. Staff 0 and an empty date mean the problem is team-wide or month-wide. */
    public static final class Issue {
        public final String type;
        public final long staff;
        public final String date;
        public final String code;
        public final int have;
        public final int want;

        public Issue(String type, long staff, String date, String code, int have, int want) {
            this.type = type;
            this.staff = staff;
            this.date = date;
            this.code = code;
            this.have = have;
            this.want = want;
        }

        @Override
        public String toString() {
            return type + " staff=" + staff + " date=" + date + " code=" + code + " have=" + have + " want=" + want;
        }
    }

    /**
     * Checks the month for the given staff between first and last (inclusive, "yyyy-MM-dd").
     * Inactive staff are skipped. A maxShifts of zero or less means no limit.
     */
    public List<Issue> check(Map<Long, Map<String, Set<String>>> month, List<TeamStore.Staff> staff,
                             Map<String, Integer> needs, String first, String last) {
        List<Issue> out = new ArrayList<>();
        for (TeamStore.Staff s : staff) {
            if (!s.active) continue;
            int shifts = 0;
            for (String d = first; d.compareTo(last) <= 0; d = addDays(d, 1)) {
                Set<String> today = codesOf(month, s.id, d);
                Set<String> prev = codesOf(month, s.id, addDays(d, -1));
                List<String> working = working(today);
                for (int i = 0; i < working.size(); i++) {
                    for (int j = i + 1; j < working.size(); j++) {
                        if (doubleClash(working.get(i), working.get(j))) {
                            out.add(new Issue(DOUBLE, s.id, d, working.get(i) + "+" + working.get(j), 1, 0));
                        }
                    }
                }
                if (offOn(today)) {
                    for (String c : working) out.add(new Issue(ON_OFF, s.id, d, c, 1, 0));
                }
                if (restBreak(prev, today)) {
                    for (String c : working) {
                        if (c.equals("D") || c.equals("A") || c.equals("X")) {
                            out.add(new Issue(REST, s.id, d, c, 1, 0));
                        }
                    }
                }
                shifts += working.size();
            }
            if (s.maxShifts > 0 && shifts > s.maxShifts) {
                out.add(new Issue(OVER, s.id, "", "", shifts, s.maxShifts));
            }
        }
        if (needs != null) {
            for (String d = first; d.compareTo(last) <= 0; d = addDays(d, 1)) {
                for (Map.Entry<String, Integer> e : needs.entrySet()) {
                    int want = e.getValue();
                    if (want <= 0) continue;
                    int have = 0;
                    for (TeamStore.Staff s : staff) {
                        if (s.active && covers(codesOf(month, s.id, d), e.getKey())) have++;
                    }
                    if (have < want) out.add(new Issue(GAP, 0, d, e.getKey(), have, want));
                }
            }
        }
        return out;
    }

    /** Two working codes on one day that cannot both be worked. A+B is allowed. */
    public boolean doubleClash(String a, String b) {
        if (a.equals(b) || !WORKING.contains(a) || !WORKING.contains(b)) return false;
        if (a.equals("X") || b.equals("X")) return true;
        if (a.equals("N") || b.equals("N")) return true;
        return (a.equals("D") && (b.equals("A") || b.equals("B")))
                || (b.equals("D") && (a.equals("A") || a.equals("B")));
    }

    /** A working code on the same day as an OFF or LV. */
    public boolean offOn(Set<String> codes) {
        if (!codes.contains("OFF") && !codes.contains("LV")) return false;
        return !working(codes).isEmpty();
    }

    /** Night or extra shift yesterday, then a day, afternoon or extra shift today. */
    public boolean restBreak(Set<String> prev, Set<String> next) {
        boolean prevLate = prev.contains("N") || prev.contains("X");
        if (!prevLate) return false;
        return next.contains("D") || next.contains("A") || next.contains("X");
    }

    static boolean isWorking(String code) {
        return WORKING.contains(code);
    }

    /** Whether a set of codes covers a need. X counts for D and N. */
    static boolean covers(Set<String> codes, String need) {
        if (codes.contains(need)) return true;
        return (need.equals("D") || need.equals("N")) && codes.contains("X");
    }

    static Set<String> codesOf(Map<Long, Map<String, Set<String>>> month, long staff, String date) {
        Map<String, Set<String>> days = month.get(staff);
        if (days == null || days.get(date) == null) return new java.util.HashSet<>();
        return days.get(date);
    }

    static List<String> working(Set<String> codes) {
        List<String> out = new ArrayList<>();
        for (String c : WORKING) {
            if (codes.contains(c)) out.add(c);
        }
        return out;
    }

    /** Adds n days to a "yyyy-MM-dd" date. */
    public static String addDays(String date, int n) {
        String[] p = date.split("-");
        GregorianCalendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        c.add(Calendar.DAY_OF_MONTH, n);
        return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    /** The first day of a "yyyyMM" month, as "yyyy-MM-dd". */
    public static String monthFirst(String yyyyMM) {
        return yyyyMM.substring(0, 4) + "-" + yyyyMM.substring(4, 6) + "-01";
    }

    /** The last day of a "yyyyMM" month, as "yyyy-MM-dd". */
    public static String monthLast(String yyyyMM) {
        int y = Integer.parseInt(yyyyMM.substring(0, 4));
        int m = Integer.parseInt(yyyyMM.substring(4, 6));
        GregorianCalendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(y, m - 1, 1);
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, c.getActualMaximum(Calendar.DAY_OF_MONTH));
    }
}
