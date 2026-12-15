package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Each issue type is shown once positive and once negative, on synthetic staff. */
public class TeamRulesTest {

    private static final String FIRST = "2026-03-01";
    private static final String LAST = "2026-03-03";

    private final TeamRules rules = new TeamRules();

    private static TeamStore.Staff staff(long id, int maxShifts) {
        return new TeamStore.Staff(id, 1, "موظف " + id, "", maxShifts, true, (int) id);
    }

    private static void put(Map<Long, Map<String, Set<String>>> m, long staff, String date, String... codes) {
        Map<String, Set<String>> days = m.get(staff);
        if (days == null) {
            days = new HashMap<>();
            m.put(staff, days);
        }
        Set<String> set = new HashSet<>(Arrays.asList(codes));
        days.put(date, set);
    }

    private static int count(List<TeamRules.Issue> issues, String type) {
        int n = 0;
        for (TeamRules.Issue i : issues) if (i.type.equals(type)) n++;
        return n;
    }

    @Test public void doubleIsFlaggedForXWithAnyCode() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "X", "D");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), null, FIRST, LAST);
        assertEquals(1, count(issues, TeamRules.DOUBLE));
    }

    @Test public void doubleIsFlaggedForDWithAOrBAndNWithAnything() {
        assertTrue(rules.doubleClash("D", "A"));
        assertTrue(rules.doubleClash("D", "B"));
        assertTrue(rules.doubleClash("N", "A"));
        assertTrue(rules.doubleClash("N", "D"));
    }

    @Test public void doubleIsNotFlaggedForAPlusB() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "A", "B");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), null, FIRST, LAST);
        assertEquals(0, count(issues, TeamRules.DOUBLE));
    }

    @Test public void restIsFlaggedAfterNightWhenNextIsDay() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "N");
        put(m, 1, "2026-03-02", "D");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), null, FIRST, LAST);
        assertEquals(1, count(issues, TeamRules.REST));
        assertEquals("2026-03-02", issues.get(0).date);
    }

    @Test public void restIsNotFlaggedWhenNightIsFollowedByOff() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "N");
        put(m, 1, "2026-03-02", "OFF");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), null, FIRST, LAST);
        assertEquals(0, count(issues, TeamRules.REST));
    }

    @Test public void restLooksBackAcrossTheFirstDayOfTheMonth() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, "2026-02-28", "N");
        put(m, 1, FIRST, "D");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), null, FIRST, LAST);
        assertEquals(1, count(issues, TeamRules.REST));
    }

    @Test public void onOffIsFlaggedForWorkingCodeOnAnOffDay() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "D", "LV");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), null, FIRST, LAST);
        assertEquals(1, count(issues, TeamRules.ON_OFF));
    }

    @Test public void onOffIsNotFlaggedForAnOffDayAlone() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "OFF");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), null, FIRST, LAST);
        assertEquals(0, count(issues, TeamRules.ON_OFF));
    }

    @Test public void gapIsFlaggedWhenNeedIsNotMet() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "D");
        Map<String, Integer> needs = new HashMap<>();
        needs.put("D", 2);
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), needs, FIRST, FIRST);
        assertEquals(1, count(issues, TeamRules.GAP));
        assertEquals(1, issues.get(0).have);
        assertEquals(2, issues.get(0).want);
    }

    @Test public void gapIsNotFlaggedWhenXCoversTheNeed() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "X");
        Map<String, Integer> needs = new HashMap<>();
        needs.put("D", 1);
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 0)), needs, FIRST, FIRST);
        assertEquals(0, count(issues, TeamRules.GAP));
    }

    @Test public void overIsFlaggedWhenMoreThanMaxShifts() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "D");
        put(m, 1, "2026-03-02", "D");
        put(m, 1, LAST, "X");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 2)), null, FIRST, LAST);
        assertEquals(1, count(issues, TeamRules.OVER));
        assertEquals(3, issues.get(0).have);
    }

    @Test public void overIsNotFlaggedAtTheLimit() {
        Map<Long, Map<String, Set<String>>> m = new HashMap<>();
        put(m, 1, FIRST, "D");
        put(m, 1, "2026-03-02", "D");
        put(m, 1, LAST, "X");
        List<TeamRules.Issue> issues = rules.check(m, Collections.singletonList(staff(1, 3)), null, FIRST, LAST);
        assertEquals(0, count(issues, TeamRules.OVER));
    }
}
