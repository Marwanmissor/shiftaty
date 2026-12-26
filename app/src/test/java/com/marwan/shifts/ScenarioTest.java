package com.marwan.shifts;

import java.util.Calendar;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Whole months, set up through the store the app itself writes, with every expected figure worked out by hand from
 * his counting model: a shift is worth its own hours, those hours are units over that hospital's chosen unit, a
 * target is compared in units, leave counts its hours and not as work, an absence keeps its hours scheduled and
 * adds nothing worked, and no unit-bearing number ever adds two hospitals together.
 *
 * Kinds: 0 day 8-20 (12h), 1 night 20-08 (12h), 2 X 8-08 (24h), 5 A 8-14 (6h), 6 B 14-20 (6h),
 * 8 AC 18 working hours, 3 off. Nothing here reads an expected value out of the code under test.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ScenarioTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }

    /** A month with nothing in it yet. */
    static MainActivity empty() {
        MainActivity a = ShotTest.open("ar", 1, true);
        a.periodOffset = -1;                 // last month, finished: every day of it is behind him
        clearMonth(a, a.periodStart(), a.periodEnd());
        return a;
    }

    /**
     * The roster is kept in the database, which a fresh test does not empty: a month another scenario wrote stays in
     * the days this one means to leave blank, and the figures come out of a month that is not the one under test.
     * Every scenario that writes a month starts here.
     */
    static void clearMonth(MainActivity a, Calendar from, Calendar to) {
        for (Calendar c = (Calendar) from.clone(); !c.after(to); c.add(Calendar.DAY_OF_MONTH, 1)) {
            List<int[]> l = a.shiftsOnL("d_", a.key(c));
            l.clear();
            a.saveShifts(a.key(c), l);
        }
    }

    /** One shift on the month's day number i (0 = first day). */
    static void shift(MainActivity a, int i, int kind, int hosp) { shift(a, i, kind, hosp, 0); }

    static void shift(MainActivity a, int i, int kind, int hosp, int st) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, i);
        String k = a.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        l.clear();
        l.add(new int[]{kind, hosp, st});
        a.saveShifts(k, l);
    }

    /** The same shift on every day of the month, which is the flat month most of these cases use. */
    static void everyDay(MainActivity a, int kind, int hosp, int fromDay, int count) {
        for (int i = fromDay; i < fromDay + count; i++) shift(a, i, kind, hosp);
    }

    static void target(MainActivity a, int hosp, int hours, int unit) {
        a.sp.edit().putInt("htl_" + hosp, hours).putInt("htu_" + hosp, unit).commit();
    }

    static PeriodAgg agg(MainActivity a) {
        return PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
    }

    static String num(double v) { return ascii(DataLayer.unitNum(v)); }

    /** The figure in ASCII digits, so the check does not depend on which digits the device prints. */
    static String ascii(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= 0x0660 && c <= 0x0669) b.append((char) ('0' + (c - 0x0660)));
            else if (c == 0x066B) b.append('.');
            // the isolates that keep a decimal figure in one run are layout, not content
            else if (c == 0x2066 || c == 0x2069) { }
            else b.append(c);
        }
        return b.toString();
    }

    // ---- a twelve-hour hospital, where a shift is one unit ----

    @Test public void twelveHourHospitalMeetsItsTargetExactly() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        everyDay(a, 0, 0, 0, 15);            // fifteen day shifts, 12h each
        PeriodAgg g = agg(a);
        assertEquals("planned hours", 180.0, g.planned, 0.0001);
        assertEquals("worked hours", 180.0, g.done, 0.0001);
        assertEquals("units at this hospital", 15.0, g.hu[0], 0.0001);
        assertEquals("the target it is measured against", 15.0, a.target(0).value(), 0.0001);
        assertEquals("no shortfall", "0", num(g.hu[0] - a.target(0).value()));
        assertEquals("shifts counted", 15, g.cnt);
    }

    @Test public void twelveHourHospitalGoesTwoShiftsOver() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        everyDay(a, 0, 0, 0, 17);            // 204 hours
        PeriodAgg g = agg(a);
        assertEquals(204.0, g.done, 0.0001);
        assertEquals(17.0, g.hu[0], 0.0001);
        assertEquals("two units over the fifteen he was asked for", 2.0,
                g.hu[0] - a.target(0).value(), 0.0001);
    }

    // ---- an eighteen-hour unit: a twelve-hour shift is two thirds of a unit ----

    @Test public void eighteenHourHospitalCountsATwelveHourShiftAsTwoThirds() {
        MainActivity a = empty();
        target(a, 1, 120, 18);
        everyDay(a, 1, 1, 0, 10);            // ten night shifts, 120 hours
        PeriodAgg g = agg(a);
        assertEquals(120.0, g.done, 0.0001);
        assertEquals("one hundred and twenty hours is six and two thirds of an eighteen hour unit", 6.6667, g.hu[1], 0.001);
        assertEquals("printed as one decimal", "6.7", num(g.hu[1]));
    }

    // ---- a twenty-four-hour unit: an X is one unit and a day shift is half of one ----

    @Test public void twentyFourHourHospitalCountsAnXAsOneUnit() {
        MainActivity a = empty();
        target(a, 1, 192, 24);
        everyDay(a, 2, 1, 0, 8);             // eight X shifts at الجوي, 24h each
        PeriodAgg g = agg(a);
        assertEquals(192.0, g.done, 0.0001);
        assertEquals(8.0, g.hu[1], 0.0001);
        assertEquals("a day shift is half a unit here", 0.5, DataLayer.unitsOf(12, 24), 0.0001);
    }

    // ---- two hospitals in one month ----

    @Test public void twoHospitalsOnTheSameDayCountOneShiftEach() {
        MainActivity a = empty();
        Calendar c = (Calendar) a.periodStart().clone();
        String k = a.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        l.clear();
        l.add(new int[]{0, 0});              // a day shift at صيدناوي
        l.add(new int[]{1, 1});              // and a night shift at الجوي, the same day
        a.saveShifts(k, l);
        PeriodAgg g = agg(a);
        assertEquals("twenty four hours between them", 24.0, g.planned, 0.0001);
        assertEquals("twelve hours each, kept apart", 12.0, g.hh[0], 0.0001);
        assertEquals(12.0, g.hh[1], 0.0001);
        assertEquals("one unit at each, never two units added together", 1.0, g.hu[0], 0.0001);
        assertEquals(1.0, g.hu[1], 0.0001);
        assertEquals("two shifts", 2, g.cnt);
    }

    @Test public void aTwentyFourHourShiftBelongsToItsOwnHospital() {
        MainActivity a = empty();
        shift(a, 3, 2, 1);                   // one X at الجوي
        PeriodAgg g = agg(a);
        assertEquals(24.0, g.hh[1], 0.0001);
        assertEquals("nothing at the other hospital", 0.0, g.hh[0], 0.0001);
        assertEquals("two units at a twelve hour hospital", 2.0, g.hu[1], 0.0001);
    }

    // ---- leave and absence ----

    @Test public void leaveReplacesATwelveHourShiftWithoutCountingAsWork() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        everyDay(a, 0, 0, 0, 14);
        shift(a, 14, 0, 0, ShiftStore.ST_LEAVE);   // the fifteenth day is leave on a day shift
        PeriodAgg g = agg(a);
        assertEquals("the month is still scheduled for fifteen shifts", 180.0, g.planned, 0.0001);
        assertEquals("fourteen were worked", 168.0, g.done, 0.0001);
        assertEquals("one day of leave", 1, g.leaveCnt);
        assertEquals("the leave still counts toward the target in units", 15.0, g.hu[0], 0.0001);
        assertEquals("fifteen shifts on the roster", 15, g.cnt);
    }

    @Test public void leaveReplacesATwentyFourHourShift() {
        MainActivity a = empty();
        target(a, 1, 192, 24);
        everyDay(a, 2, 1, 0, 7);
        shift(a, 6, 2, 1, ShiftStore.ST_LEAVE);   // the seventh X is the day he took as leave
        PeriodAgg g = agg(a);
        assertEquals("seven X shifts, one of them leave", 168.0, g.planned, 0.0001);
        assertEquals("six were worked", 144.0, g.done, 0.0001);
        assertEquals("the leave is worth its own twenty four hours", 7.0, g.hu[1], 0.0001);
    }

    @Test public void anAbsenceKeepsItsHoursScheduledAndAddsNothingWorked() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        everyDay(a, 0, 0, 0, 15);
        shift(a, 5, 0, 0, ShiftStore.ST_ABSENT);
        PeriodAgg g = agg(a);
        assertEquals(180.0, g.planned, 0.0001);
        assertEquals("one shift not attended", 168.0, g.done, 0.0001);
        assertEquals("one absence", 1, g.absentCnt);
        assertEquals("and no leave", 0, g.leaveCnt);
        assertEquals("counted on the roster", 15, g.cnt);
    }

    // ---- fractions and the small codes ----

    @Test public void aSixHourCodeKeepsItsFractionOfAUnit() {
        MainActivity a = empty();
        target(a, 1, 120, 18);
        everyDay(a, 5, 1, 0, 20);            // twenty A shifts at الجوي, 6h each
        PeriodAgg g = agg(a);
        assertEquals(120.0, g.done, 0.0001);
        assertEquals("six hours over eighteen is a third of a unit, twenty times", 6.6667, g.hu[1], 0.001);
        assertEquals("a third is rounded, never truncated", "6.7", num(g.hu[1]));
        assertEquals("one third on its own reads 0.3", "0.3", num(DataLayer.unitsOf(6, 18)));
    }


    // ---- a shift that runs past midnight ----

    @Test public void aShiftCrossingMidnightKeepsAllItsHoursAndTheNextDayToo() {
        MainActivity a = empty();
        target(a, 1, 240, 24);
        shift(a, 0, 2, 1);                   // an X, 08:00 to 08:00 the next morning
        shift(a, 1, 0, 1);                   // and the day shift that follows it
        PeriodAgg g = agg(a);
        assertEquals("the X keeps its twenty four hours even though it ends the next morning", 24.0, g.hh[1] - 12.0, 0.0001);
        assertEquals("both shifts are on the roster", 36.0, g.planned, 0.0001);
        assertEquals("an X is one unit here and the day shift half of one", 1.5, g.hu[1], 0.0001);
    }

    // ---- leave and absence on days that already carry work ----

    @Test public void leaveOnADayThatAlsoHasAShiftAtTheOtherHospital() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        Calendar c = (Calendar) a.periodStart().clone();
        String k = a.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        l.clear();
        l.add(new int[]{0, 0, ShiftStore.ST_LEAVE});   // leave on a day shift at صيدناوي
        l.add(new int[]{1, 1});                        // and a night shift worked at الجوي
        a.saveShifts(k, l);
        PeriodAgg g = agg(a);
        assertEquals("twenty four hours scheduled", 24.0, g.planned, 0.0001);
        assertEquals("only the night was worked", 12.0, g.done, 0.0001);
        assertEquals("one day of leave", 1, g.leaveCnt);
        assertEquals("the leave is worth a unit at its own hospital", 1.0, g.hu[0], 0.0001);
        assertEquals("and the night a unit at the other", 1.0, g.hu[1], 0.0001);
    }

    @Test public void anAbsenceOnADayThatAlsoCarriesLeave() {
        MainActivity a = empty();
        Calendar c = (Calendar) a.periodStart().clone();
        String k = a.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        l.clear();
        l.add(new int[]{0, 0, ShiftStore.ST_ABSENT});
        l.add(new int[]{0, 1, ShiftStore.ST_LEAVE});
        a.saveShifts(k, l);
        PeriodAgg g = agg(a);
        assertEquals("both shifts keep their hours scheduled", 24.0, g.planned, 0.0001);
        assertEquals("neither was worked", 0.0, g.done, 0.0001);
        assertEquals("one absence", 1, g.absentCnt);
        assertEquals("one leave", 1, g.leaveCnt);
    }

    // ---- a month that is still running ----

    @Test public void aMonthInProgressCountsOnlyTheDaysThatHaveCome() {
        MainActivity a = ShotTest.open("ar", 1, true);
        // the day shift starts at midnight here: «worked» counts a shift that has begun, so with the real 08:00
        // start this test passed every afternoon and failed after midnight, in CI and here alike
        a.sp.edit().putInt("st_0", 0).commit();
        MainActivity.applyTimes(a.sp);
        a.periodOffset = 0;                  // the month he is in now
        target(a, 0, 372, 12);
        everyDay(a, 0, 0, 0, 31);            // a day shift on every day the month has
        int elapsed = 0;
        for (Calendar c = (Calendar) a.periodStart().clone(); !c.after(a.today()); c.add(Calendar.DAY_OF_MONTH, 1)) elapsed++;
        PeriodAgg g = agg(a);
        assertEquals("the whole month is scheduled", 12.0 * 31, g.planned, 0.0001);
        assertEquals("but only the days that have come are worked", 12.0 * elapsed, g.done, 0.0001);
        assertEquals("the elapsed share of the month", elapsed / 31.0, g.elapsed, 0.001);
    }

    // ---- weeks ----

    @Test public void theWeeklyBarsAddUpToTheMonthAndTheFirstWeekIsShort() {
        MainActivity a = empty();
        everyDay(a, 0, 0, 0, 30);            // every day of a finished thirty day month
        PeriodAgg g = agg(a);
        double sum = 0;
        for (double w : g.week) sum += w;
        assertEquals("the weeks hold the month's hours", 360.0, sum, 0.0001);
        assertTrue("a month whose first day is not the first day of the week starts with a short week",
                g.week[0] < 12.0 * 7);
    }


    // ---- the last elapsed day ----

    static int elapsedDays(MainActivity a) {
        int n = 0;
        for (Calendar c = (Calendar) a.periodStart().clone(); !c.after(a.today()); c.add(Calendar.DAY_OF_MONTH, 1)) n++;
        return n;
    }

    @Test public void theTargetIsMetExactlyOnTheLastElapsedDay() {
        MainActivity a = ShotTest.open("ar", 1, true);
        a.sp.edit().putInt("st_0", 0).commit();   // the same midnight start, for the same reason
        MainActivity.applyTimes(a.sp);
        a.periodOffset = 0;                    // the month he is in now
        Calendar ps = a.periodStart(), pe = a.periodEnd();
        clearMonth(a, ps, pe);
        int elapsed = elapsedDays(a);
        for (int i = 0; i < elapsed; i++) {    // one day shift on each day that has come
            Calendar c = (Calendar) ps.clone();
            c.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> l = a.shiftsOnL("d_", a.key(c));
            l.clear();
            l.add(new int[]{0, 0, 0});
            a.saveShifts(a.key(c), l);
        }
        a.sp.edit().putInt("htl_0", 12 * elapsed).putInt("htu_0", 12).commit();
        PeriodAgg g = PeriodAgg.of(a, ps, pe, a.today());
        assertEquals("every elapsed day worked", 12.0 * elapsed, g.done, 0.0001);
        assertEquals("the target is exactly those shifts in units", elapsed, g.hu[0], 0.0001);
        assertEquals("met exactly, nothing over", 0.0,
                g.hu[0] - a.target(0).value(), 0.0001);
        assertEquals("and nothing scheduled beyond them yet", 12.0 * elapsed, g.planned, 0.0001);
    }

    // ---- a month with an extra day ----

    @Test public void aThirtyOneDayMonthCarriesItsThirtyFirstDay() {
        MainActivity a = empty();
        a.periodOffset = -2;                  // a finished month that has thirty one days
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            List<int[]> l = a.shiftsOnL("d_", a.key(c));
            l.clear();
            a.saveShifts(a.key(c), l);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        everyDay(a, 0, 0, 0, 31);
        PeriodAgg g = agg(a);
        assertEquals("thirty one days at twelve hours", 372.0, g.planned, 0.0001);
        double sum = 0;
        for (double w : g.week) sum += w;
        assertEquals("the weeks hold all of it", 372.0, sum, 0.0001);
    }


    @Test public void leaveOnADayThatAlsoCarriesAWorkedShiftAtTheSameHospital() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        Calendar c = (Calendar) a.periodStart().clone();
        String k = a.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        l.clear();
        l.add(new int[]{0, 0, ShiftStore.ST_LEAVE});   // a day shift taken as leave
        l.add(new int[]{1, 0});                        // and the night he actually worked there
        a.saveShifts(k, l);
        PeriodAgg g = agg(a);
        assertEquals("twenty four hours scheduled at the one hospital", 24.0, g.planned, 0.0001);
        assertEquals("only the night was worked", 12.0, g.done, 0.0001);
        assertEquals("two entries on the roster", 2, g.cnt);
        assertEquals("both are worth a unit toward the target", 2.0, g.hu[0], 0.0001);
        assertEquals("one of them is leave", 1, g.leaveCnt);
    }

    @Test public void aThirdHospitalCarriesItsOwnColumnAndNothingElse() {
        MainActivity a = empty();
        target(a, 2, 96, 24);
        everyDay(a, 2, 2, 0, 4);              // four X shifts at the hospital he made up
        PeriodAgg g = agg(a);
        assertEquals(96.0, g.hh[2], 0.0001);
        assertEquals("four units of twenty four hours", 4.0, g.hu[2], 0.0001);
        assertEquals("and nothing at either of the other two", 0.0, g.hh[0] + g.hh[1], 0.0001);
        assertEquals("the month is those four shifts", 96.0, g.planned, 0.0001);
    }

    @Test public void anEighteenHourCodeIsExactlyOneUnitAtAnEighteenHourHospital() {
        MainActivity a = empty();
        target(a, 1, 180, 18);
        everyDay(a, 8, 1, 0, 10);             // ten AC shifts at الجوي, eighteen working hours each
        PeriodAgg g = agg(a);
        assertEquals(180.0, g.done, 0.0001);
        assertEquals("eighteen hours over eighteen is one unit, ten times", 10.0, g.hu[1], 0.0001);
        assertEquals("printed without a fraction", "10", num(g.hu[1]));
    }


    // ---- hospitals with nothing in them ----

    @Test public void aHospitalWithATargetAndNoShiftsReadsZero() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        shift(a, 0, 0, 1);                   // the only shift is at the other hospital
        PeriodAgg g = agg(a);
        assertEquals("no hours at the hospital with the target", 0.0, g.hh[0], 0.0001);
        assertEquals("no units either", 0.0, g.hu[0], 0.0001);
        assertEquals("and its target still stands", 15.0, a.target(0).value(), 0.0001);
    }

    @Test public void aHospitalWithShiftsAndNoTargetReadsNothingToCompare() {
        MainActivity a = empty();
        shift(a, 0, 0, 0);
        shift(a, 1, 0, 0);
        PeriodAgg g = agg(a);
        assertEquals(24.0, g.done, 0.0001);
        assertFalse("no target stored", a.target(0).isSet());
        assertEquals("so nothing to divide it by", 0.0, a.target(0).value(), 0.0001);
    }

    @Test public void aThirdHospitalWithNothingInItStaysEmpty() {
        MainActivity a = empty();
        target(a, 0, 180, 12);
        everyDay(a, 0, 0, 0, 15);
        assertEquals("the hospital he made up has no hours", 0.0, agg(a).hh[2], 0.0001);
        assertEquals("and no shifts", 0, agg(a).hc[2]);
    }
}
