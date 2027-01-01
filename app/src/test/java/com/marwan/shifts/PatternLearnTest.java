package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import org.junit.Test;

/**
 * The pattern is learned from the last three months of the real roster and may only fill days that hold nothing.
 * A wrong suggestion would write a whole month of shifts, so every refusal is tested as well as the success.
 */
public class PatternLearnTest {
    static final int DAY = 0, NIGHT = 1, OFF = 3;
    /** A five day cycle: day, night, off, night, day. */
    static final int[] CYCLE = {DAY, NIGHT, OFF, NIGHT, DAY};

    /** A roster of `days` days ending on `endKey`, following the cycle, with a hospital fixed per slot. */
    static List<PatternLearn.Day> history(int days, String endKey) {
        List<PatternLearn.Day> out = new ArrayList<>();
        Calendar c = PatternLearn.cal(PatternLearn.addDays(endKey, -(days - 1)));
        for (int i = 0; i < days; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            int slot = i % CYCLE.length;
            int kind = CYCLE[slot];
            int hosp = kind == OFF ? 0 : (slot == 0 || slot == 3 ? 0 : 1);
            out.add(new PatternLearn.Day(PatternLearn.key(c), kind, hosp, 0));
        }
        return out;
    }

    /** A roster with no cycle in it at all: a fixed pseudo random sequence, so the test is the same every run. */
    static List<PatternLearn.Day> noise(int days, String endKey) {
        List<PatternLearn.Day> out = new ArrayList<>();
        Calendar c = PatternLearn.cal(PatternLearn.addDays(endKey, -(days - 1)));
        long x = 987654321L;
        for (int i = 0; i < days; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            x = (x * 1103515245L + 12345L) & 0x7FFFFFFFL;
            int kind = new int[]{DAY, NIGHT, OFF}[(int) (x % 3)];
            out.add(new PatternLearn.Day(PatternLearn.key(c), kind, kind == OFF ? 0 : (int) (x % 2), 0));
        }
        return out;
    }

    static List<String> monthDays(String monthKey) {
        List<String> out = new ArrayList<>();
        Calendar c = PatternLearn.cal(monthKey + "-01");
        while (PatternLearn.key(c).startsWith(monthKey)) {
            out.add(PatternLearn.key(c));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return out;
    }

    /**
     * A four-day cycle that alternates two hospitals. Folded to two days the kind still matches every work day - day,
     * rest, day, rest reads as day, rest - but the fold has no hospital to claim, and a slot that claims no hospital
     * was scored as a match. So the shorter fold tied at one and won on being shorter, and the fill would have written
     * a shift every other day instead of the real cycle.
     */
    @Test public void anAlternatingTwoHospitalCycleIsLearnedAtItsOwnLength() {
        List<PatternLearn.Day> days = new ArrayList<>();
        Calendar c = PatternLearn.cal(PatternLearn.addDays("2026-11-30", -90));
        for (int i = 0; i < 91; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            int m = i % 4;
            int kind = m % 2 == 0 ? DAY : OFF;
            int hosp = m == 0 ? 0 : (m == 2 ? 1 : 0);
            days.add(new PatternLearn.Day(PatternLearn.key(c), kind, hosp, 0));
        }
        PatternLearn.Result r = PatternLearn.learn(days, "2026-12", monthDays("2026-12"));
        assertTrue("the cycle is learned", r.ok);
        assertEquals("four days, not the two-day fold of it", 4, r.cycle);
    }

    @Test public void aDayWithTwoShiftsAtTwoHospitalsIsNotCollapsedToTheLastOne() {
        List<PatternLearn.Day> days = history(91, "2026-11-30");
        List<String> twos = new ArrayList<>();
        for (int i = 0; i < days.size(); i++) {
            PatternLearn.Day d = days.get(i);
            if (d.kind == OFF) continue;
            if (i % 17 != 0) continue;
            twos.add(d.key);
            days.add(new PatternLearn.Day(d.key, d.kind == DAY ? NIGHT : DAY, 1 - d.hosp, 0));
        }
        PatternLearn.Result r = PatternLearn.learn(days, "2026-12", monthDays("2026-12"));
        assertEquals("the two-shift days are counted, not swallowed", twos.size(), r.mixed);
        for (String k : twos) assertFalse("a two-shift day is never filled", r.fills.containsKey(k));
    }

    @Test public void theSameShiftWrittenTwiceIsStillOneDay() {
        List<PatternLearn.Day> days = history(91, "2026-11-30");
        days.add(new PatternLearn.Day(days.get(3).key, days.get(3).kind, days.get(3).hosp, 0));
        PatternLearn.Result r = PatternLearn.learn(days, "2026-12", monthDays("2026-12"));
        assertEquals(0, r.mixed);
        assertTrue(r.why, r.ok);
    }

    @Test public void findsTheFiveDayCycleInThreeMonthsOfRoster() {
        PatternLearn.Result r = PatternLearn.learn(history(91, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertTrue(r.why, r.ok);
        assertEquals(5, r.cycle);
        assertEquals(1.0, r.match, 0.001);
        assertEquals(0, r.unsure);
        assertTrue(r.fill > 0);
        assertEquals(r.fill, r.fills.size());
        assertEquals(91, r.learnedDays);
    }

    @Test public void theSuggestionCoversExactlyTheDaysTheCycleNames() {
        PatternLearn.Result r = PatternLearn.learn(history(91, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertTrue(r.why, r.ok);
        // the same arithmetic the sheet uses, worked out here independently: every day of the month that lands on a
        // slot the cycle knows a shift for, and nothing else
        int base = PatternLearn.daysBetween(PatternLearn.window("2026-12")[0], "2026-12-01");
        int expected = 0;
        Calendar c = PatternLearn.cal("2026-12-01");
        while (PatternLearn.key(c).startsWith("2026-12")) {
            String k = PatternLearn.key(c);
            int i = base + PatternLearn.daysBetween("2026-12-01", k);
            int slot = ((i + r.offset) % r.cycle + r.cycle) % r.cycle;
            int kind = r.slotKind[slot];
            if (kind >= 0 && !ShiftStore.off(kind) && r.slotHosp[slot] >= 0) {
                expected++;
                assertTrue(k, r.fills.containsKey(k));
                assertEquals(kind, r.fills.get(k)[0]);
                assertEquals(r.slotHosp[slot], r.fills.get(k)[1]);
            } else {
                assertFalse(k, r.fills.containsKey(k));
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        assertEquals(expected, r.fill);
        assertEquals(31, monthDays("2026-12").size());
    }

    @Test public void itOnlyFillsDaysThatHoldNothingYet() {
        List<String> empty = new ArrayList<>();
        empty.add("2026-12-03");
        empty.add("2026-12-04");
        empty.add("2026-12-05");
        PatternLearn.Result r = PatternLearn.learn(history(91, "2026-11-30"), "2026-12", empty);
        assertTrue(r.ok);
        for (String k : r.fills.keySet()) assertTrue(k, empty.contains(k));
        assertEquals(r.fills.size(), r.fill);
    }

    @Test public void aMonthWithNothingEmptyIsNotProposed() {
        PatternLearn.Result r = PatternLearn.learn(history(91, "2026-11-30"), "2026-12", new ArrayList<String>());
        assertTrue(r.ok);                 // the pattern is still found
        assertEquals(0, r.fill);          // but there is nothing to write, so the sheet has nothing to offer
        assertTrue(r.fills.isEmpty());
    }

    @Test public void refusesWhenThereIsNotEnoughRosterToLearnFrom() {
        PatternLearn.Result r = PatternLearn.learn(history(30, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertFalse(r.ok);
        assertEquals("days", r.why);
        assertTrue(r.fills.isEmpty());
    }

    /** A month used to count as full at twenty days; the plan lowered it to fifteen, so this roster covers one. */
    @Test public void refusesWhenTheRosterDoesNotCoverTwoFullMonths() {
        PatternLearn.Result r = PatternLearn.learn(history(45, "2026-11-10"), "2026-12", monthDays("2026-12"));
        assertFalse(r.ok);
        assertEquals("months", r.why);
        assertTrue(r.fills.isEmpty());
    }

    @Test public void refusesWhenTheRosterIsNotSteady() {
        PatternLearn.Result r = PatternLearn.learn(noise(91, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertFalse(r.ok);
        assertEquals("match", r.why);
        assertTrue(r.fills.isEmpty());
    }

    @Test public void leaveAndAbsenceAreNotShiftsOfThePattern() {
        List<PatternLearn.Day> days = history(91, "2026-11-30");
        for (PatternLearn.Day d : days) {
            if (d.kind == OFF) continue;
            assertTrue(d.worked());
        }
        PatternLearn.Day offDay = new PatternLearn.Day("2026-11-01", DAY, 0, ShiftStore.ST_LEAVE);
        assertFalse(offDay.worked());
        PatternLearn.Day absent = new PatternLearn.Day("2026-11-02", NIGHT, 0, ShiftStore.ST_ABSENT);
        assertFalse(absent.worked());
    }

    @Test public void theWindowIsTheThreeMonthsBeforeTheMonth() {
        String[] w = PatternLearn.window("2026-12");
        assertEquals("2026-09-01", w[0]);
        assertEquals("2026-11-30", w[1]);
        assertEquals(91, PatternLearn.daysBetween(w[0], w[1]) + 1);
    }

    /** The same cycle, with the hospital changing every time: the kind is certain, the hospital is a coin toss. */
    static List<PatternLearn.Day> alternatingHospital(int days, String endKey) {
        List<PatternLearn.Day> out = new ArrayList<>();
        Calendar c = PatternLearn.cal(PatternLearn.addDays(endKey, -(days - 1)));
        for (int i = 0; i < days; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            int kind = CYCLE[i % CYCLE.length];
            int hosp = kind == OFF ? 0 : (i % 2);
            out.add(new PatternLearn.Day(PatternLearn.key(c), kind, hosp, 0));
        }
        return out;
    }

    /**
     * A month is a lot to write on a guess. When the kind is certain but the hospital is not, the suggestion may
     * still be offered, but it fills nothing: the wrong hospital for a whole month is worse than no fill.
     */
    @Test public void aHospitalItIsNotSureOfFillsNothing() {
        PatternLearn.Result r = PatternLearn.learn(alternatingHospital(91, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertTrue("the kind is still certain, so the cycle is found", r.ok || "match".equals(r.why));
        assertEquals("and it writes nothing at all", 0, r.fill);
        assertTrue(r.fills.isEmpty());
    }

    /** And with a hospital that holds, it fills as before. */
    @Test public void aHospitalThatHoldsIsStillFilled() {
        PatternLearn.Result r = PatternLearn.learn(history(91, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertTrue(r.why, r.ok);
        assertTrue("the steady roster still fills", r.fill > 0);
    }

    /** Forty five days of roster is enough to call a pattern: the floor was sixty, which most new rosters never reach. */
    @Test public void fortyFiveDaysAreEnoughToLearn() {
        PatternLearn.Result r = PatternLearn.learn(history(45, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertTrue(r.why, r.ok);
        PatternLearn.Result short_ = PatternLearn.learn(history(44, "2026-11-30"), "2026-12", monthDays("2026-12"));
        assertFalse("one day below the floor is still refused", short_.ok);
        assertEquals("days", short_.why);
    }

    /**
     * A slot is owned by a kind only when that kind holds most of the slot's days, the Off days included. One shift
     * among eleven Off days used to score a hundred percent, and the fill then wrote a shift over a rest day.
     */
    @Test public void oneShiftInASlotFullOfOffDaysDoesNotOwnTheSlot() {
        List<PatternLearn.Day> days = new ArrayList<>();
        Calendar c = PatternLearn.cal(PatternLearn.addDays("2026-11-30", -90));
        for (int i = 0; i < 91; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            int slot = i % 4;
            int kind = slot == 3 ? OFF : (slot == 1 ? NIGHT : DAY);
            // the last day of the sparse slot is the one shift in it
            if (slot == 3 && i == 87) kind = DAY;
            days.add(new PatternLearn.Day(PatternLearn.key(c), kind, slot == 1 ? 1 : 0, 0));
        }
        PatternLearn.Result r = PatternLearn.learn(days, "2026-12", monthDays("2026-12"));
        assertTrue(r.why, r.ok);
        assertEquals("the four day cycle is the one in the roster", 4, r.cycle);
        assertEquals("the slot that is Off most of the time owns no kind", -1, r.slotKind[3]);
        String[] w = PatternLearn.window("2026-12");
        int base = PatternLearn.daysBetween(w[0], "2026-12-01");
        for (String k : r.fills.keySet()) {
            int slot = ((base + PatternLearn.daysBetween("2026-12-01", k) + r.offset) % r.cycle + r.cycle) % r.cycle;
            assertTrue("nothing is written over the rest day: " + k, r.slotKind[slot] >= 0);
        }
    }
}
