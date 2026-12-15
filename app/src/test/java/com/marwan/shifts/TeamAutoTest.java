package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Auto-fill is a proposal: it must fill needs, never break REST, ON_OFF or OVER, and never edit typed cells. */
public class TeamAutoTest {

    private static final String FIRST = "2026-03-01";
    private static final String SECOND = "2026-03-02";
    private static final String LAST = "2026-03-03";

    private final TeamRules rules = new TeamRules();
    private final TeamAuto auto = new TeamAuto();

    private static TeamStore.Staff staff(long id, int ord, int maxShifts) {
        return new TeamStore.Staff(id, 1, "موظف " + id, "", maxShifts, true, ord);
    }

    private static void put(Map<Long, Map<String, Set<String>>> m, long staff, String date, String... codes) {
        Map<String, Set<String>> days = m.get(staff);
        if (days == null) {
            days = new HashMap<>();
            m.put(staff, days);
        }
        days.put(date, new HashSet<>(Arrays.asList(codes)));
    }

    private static Map<Long, Map<String, Set<String>>> withChanges(Map<Long, Map<String, Set<String>>> base,
                                                                   List<TeamStore.Change> changes) {
        Map<Long, Map<String, Set<String>>> out = new HashMap<>();
        for (Map.Entry<Long, Map<String, Set<String>>> e : base.entrySet()) {
            Map<String, Set<String>> days = new HashMap<>();
            for (Map.Entry<String, Set<String>> d : e.getValue().entrySet()) {
                days.put(d.getKey(), new HashSet<>(d.getValue()));
            }
            out.put(e.getKey(), days);
        }
        for (TeamStore.Change ch : changes) {
            Map<String, Set<String>> days = out.get(ch.staff);
            if (days == null) {
                days = new HashMap<>();
                out.put(ch.staff, days);
            }
            Set<String> codes = days.get(ch.date);
            if (codes == null) {
                codes = new HashSet<>();
                days.put(ch.date, codes);
            }
            codes.add(ch.code);
        }
        return out;
    }

    private static Map<String, Integer> needs(String code, int n) {
        Map<String, Integer> m = new HashMap<>();
        m.put(code, n);
        return m;
    }

    private static int count(List<TeamRules.Issue> issues, String type) {
        int n = 0;
        for (TeamRules.Issue i : issues) if (i.type.equals(type)) n++;
        return n;
    }

    @Test public void autoFillsTheNightNeedWithOnePersonPerDay() {
        List<TeamStore.Staff> team = Arrays.asList(staff(1, 1, 0), staff(2, 2, 0));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        List<TeamStore.Change> plan = auto.plan(month, team, needs("N", 1), rules, FIRST, LAST);
        assertEquals(3, plan.size());
        Map<Long, Map<String, Set<String>>> after = withChanges(month, plan);
        assertEquals(0, rules.check(after, team, needs("N", 1), FIRST, LAST).size());
    }

    @Test public void autoNeverPutsADayAfterANightOnTheSameStaff() {
        List<TeamStore.Staff> team = Arrays.asList(staff(1, 1, 0), staff(2, 2, 0));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        put(month, 1, FIRST, "N");
        List<TeamStore.Change> plan = auto.plan(month, team, needs("D", 1), rules, FIRST, LAST);
        Map<Long, Map<String, Set<String>>> after = withChanges(month, plan);
        assertEquals(0, count(rules.check(after, team, null, FIRST, LAST), TeamRules.REST));
        for (TeamStore.Change ch : plan) {
            assertTrue(!(ch.staff == 1 && ch.date.equals(SECOND)));
        }
    }

    @Test public void autoRespectsOffAndLeave() {
        List<TeamStore.Staff> team = Arrays.asList(staff(1, 1, 0), staff(2, 2, 0));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        put(month, 1, FIRST, "LV");
        List<TeamStore.Change> plan = auto.plan(month, team, needs("N", 1), rules, FIRST, FIRST);
        assertEquals(1, plan.size());
        assertEquals(2L, plan.get(0).staff);
    }

    @Test public void autoRespectsMaxShifts() {
        List<TeamStore.Staff> team = Arrays.asList(staff(1, 1, 1), staff(2, 2, 0));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        put(month, 1, FIRST, "D");
        List<TeamStore.Change> plan = auto.plan(month, team, needs("D", 1), rules, FIRST, SECOND);
        assertEquals(1, plan.size());
        assertEquals(2L, plan.get(0).staff);
    }

    @Test public void autoNeverEditsATypedCell() {
        List<TeamStore.Staff> team = Arrays.asList(staff(1, 1, 0), staff(2, 2, 0), staff(3, 3, 0));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        put(month, 1, FIRST, "D");
        put(month, 2, FIRST, "A");
        List<TeamStore.Change> plan = auto.plan(month, team, needs("D", 2), rules, FIRST, FIRST);
        assertEquals(1, plan.size());
        assertEquals(3L, plan.get(0).staff);
        assertTrue(plan.get(0).add);
        assertEquals(new HashSet<>(Arrays.asList("D")), month.get(1L).get(FIRST));
        assertEquals(new HashSet<>(Arrays.asList("A")), month.get(2L).get(FIRST));
    }

    @Test public void autoLeavesAnUnfillableNeedAsAGap() {
        List<TeamStore.Staff> team = Collections.singletonList(staff(1, 1, 0));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        Map<String, Integer> needs = needs("D", 2);
        List<TeamStore.Change> plan = auto.plan(month, team, needs, rules, FIRST, LAST);
        assertEquals(3, plan.size());
        List<TeamRules.Issue> issues = rules.check(withChanges(month, plan), team, needs, FIRST, LAST);
        assertEquals(3, count(issues, TeamRules.GAP));
    }

    @Test public void autoIsDeterministic() {
        List<TeamStore.Staff> team = Arrays.asList(staff(1, 1, 0), staff(2, 2, 0), staff(3, 3, 0));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        Map<String, Integer> needs = new HashMap<>();
        needs.put("N", 1);
        needs.put("D", 1);
        List<TeamStore.Change> a = auto.plan(month, team, needs, rules, FIRST, LAST);
        List<TeamStore.Change> b = auto.plan(month, team, needs, rules, FIRST, LAST);
        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).staff, b.get(i).staff);
            assertEquals(a.get(i).date, b.get(i).date);
            assertEquals(a.get(i).code, b.get(i).code);
        }
    }
}
