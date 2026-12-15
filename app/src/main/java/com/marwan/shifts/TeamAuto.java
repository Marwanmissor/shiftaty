package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Proposes shifts that fill the team needs. It only proposes: it writes nothing, and it never removes or
 * edits a cell that is already there. Anything it cannot fill stays a GAP for the supervisor to see.
 */
public class TeamAuto {

    private static final String[] FILL_ORDER = {"N", "D", "A", "B"};

    /**
     * Greedy by day, then by code in the order N, D, A, B. For each open slot the eligible staff member with
     * the fewest shifts so far is chosen; ties go to the fewest of that code, then to ord, then to id.
     */
    public List<TeamStore.Change> plan(Map<Long, Map<String, Set<String>>> month, List<TeamStore.Staff> staff,
                                       Map<String, Integer> needs, TeamRules rules, String first, String last) {
        List<TeamStore.Change> out = new ArrayList<>();
        if (needs == null || first.compareTo(last) > 0) return out;

        Map<Long, Map<String, Set<String>>> work = copy(month);
        List<TeamStore.Staff> order = new ArrayList<>(staff);
        Collections.sort(order, new Comparator<TeamStore.Staff>() {
            @Override
            public int compare(TeamStore.Staff a, TeamStore.Staff b) {
                if (a.ord != b.ord) return a.ord < b.ord ? -1 : 1;
                return a.id < b.id ? -1 : (a.id == b.id ? 0 : 1);
            }
        });

        for (String d = first; d.compareTo(last) <= 0; d = TeamRules.addDays(d, 1)) {
            for (String code : FILL_ORDER) {
                Integer n = needs.get(code);
                int need = n == null ? 0 : n;
                while (need > 0 && coverage(work, order, code, d) < need) {
                    TeamStore.Staff best = null;
                    int bestTotal = 0;
                    int bestCode = 0;
                    for (TeamStore.Staff s : order) {
                        if (!s.active) continue;
                        int total = shifts(work, s.id, first, last);
                        if (!eligible(work, s, code, d, total, rules)) continue;
                        int ofCode = countCode(work, s.id, code, first, last);
                        if (best == null || total < bestTotal || (total == bestTotal && ofCode < bestCode)) {
                            best = s;
                            bestTotal = total;
                            bestCode = ofCode;
                        }
                    }
                    if (best == null) break;
                    add(work, best.id, d, code);
                    out.add(new TeamStore.Change(best.id, d, code, true));
                }
            }
        }
        return out;
    }

    private static boolean eligible(Map<Long, Map<String, Set<String>>> work, TeamStore.Staff s, String code,
                                    String d, int total, TeamRules rules) {
        if (s.maxShifts > 0 && total >= s.maxShifts) return false;
        Set<String> today = TeamRules.codesOf(work, s.id, d);
        for (String c : today) {
            if (TeamRules.isWorking(c) || c.equals("OFF") || c.equals("LV")) return false;
        }
        Set<String> placed = new HashSet<>();
        placed.add(code);
        Set<String> prev = TeamRules.codesOf(work, s.id, TeamRules.addDays(d, -1));
        Set<String> next = TeamRules.codesOf(work, s.id, TeamRules.addDays(d, 1));
        return !rules.restBreak(prev, placed) && !rules.restBreak(placed, next);
    }

    /** Active staff whose codes cover the need on that day. X counts for D and N. */
    private static int coverage(Map<Long, Map<String, Set<String>>> work, List<TeamStore.Staff> order,
                                String code, String d) {
        int have = 0;
        for (TeamStore.Staff s : order) {
            if (s.active && TeamRules.covers(TeamRules.codesOf(work, s.id, d), code)) have++;
        }
        return have;
    }

    private static int shifts(Map<Long, Map<String, Set<String>>> work, long staff, String first, String last) {
        int total = 0;
        for (String d = first; d.compareTo(last) <= 0; d = TeamRules.addDays(d, 1)) {
            total += TeamRules.working(TeamRules.codesOf(work, staff, d)).size();
        }
        return total;
    }

    private static int countCode(Map<Long, Map<String, Set<String>>> work, long staff, String code,
                                 String first, String last) {
        int total = 0;
        for (String d = first; d.compareTo(last) <= 0; d = TeamRules.addDays(d, 1)) {
            if (TeamRules.codesOf(work, staff, d).contains(code)) total++;
        }
        return total;
    }

    private static void add(Map<Long, Map<String, Set<String>>> work, long staff, String d, String code) {
        Map<String, Set<String>> days = work.get(staff);
        if (days == null) {
            days = new HashMap<>();
            work.put(staff, days);
        }
        Set<String> codes = days.get(d);
        if (codes == null) {
            codes = new HashSet<>();
            days.put(d, codes);
        }
        codes.add(code);
    }

    private static Map<Long, Map<String, Set<String>>> copy(Map<Long, Map<String, Set<String>>> month) {
        Map<Long, Map<String, Set<String>>> out = new HashMap<>();
        for (Map.Entry<Long, Map<String, Set<String>>> e : month.entrySet()) {
            Map<String, Set<String>> days = new HashMap<>();
            for (Map.Entry<String, Set<String>> d : e.getValue().entrySet()) {
                days.put(d.getKey(), new HashSet<>(d.getValue()));
            }
            out.put(e.getKey(), days);
        }
        return out;
    }
}
