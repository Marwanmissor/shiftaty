package com.marwan.shifts;

import java.util.Calendar;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The shift unit count. One unit is what one shift means at that hospital, which is the length he picked in the
 * target editor, so a shift contributes its own hours over that hospital's unit: an X is two units at a twelve
 * hour hospital and one and a third at an eighteen hour one.
 *
 * Two rosters are pinned here by hand. The first is constructed to carry an X, a six-hour kind, a leave shift, an
 * absence and a day still ahead. The second is his own December, counted from the roster he exported: صيدناوي
 * fifteen night shifts, two of them taken as leave, and الجوي six X and six BC, which is twenty-one units against
 * a target of seventeen. Neither expectation is computed by the code under test.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class UnitCountTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.LATE_MONTH); }


    static MainActivity bare(int unit0, int unit1, int target0, int target1) {
        MainActivity a = ShotTest.open("ar", 1, true);
        android.content.SharedPreferences.Editor ed = a.sp.edit();
        ed.putString("hids", "0,1")
          .putString("h0", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0635\u064a\u062f\u0646\u0627\u0648\u064a")
          .putString("h1", "\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u062c\u0648\u064a \u0627\u0644\u062a\u062e\u0635\u0635\u064a")
          .putInt("htu_0", unit0).putInt("htu_1", unit1)
          .putInt("ht_" + 0 + "_" + MainActivity.key(a.periodStart()), target0)
          .putInt("ht_" + 1 + "_" + MainActivity.key(a.periodStart()), target1);
        ed.apply();
        a.hidsC = null;
        // every day of the period starts empty, so the seed cannot leak into the count
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            List<int[]> l = a.shiftsOnL("d_", a.key(c));
            l.clear();
            a.saveShifts(a.key(c), l);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return a;
    }

    static void put(MainActivity a, int dayOffset, int kind, int hosp, int status) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, dayOffset);
        String k = a.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        l.add(status == 0 ? new int[]{kind, hosp} : new int[]{kind, hosp, status});
        a.saveShifts(k, l);
    }

    static Calendar day(MainActivity a, int off) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, off);
        return c;
    }

    /**
     * Seven entries at one hospital: two day shifts, an A, a night taken as leave, a day marked absent, a day
     * still ahead, and an X. Ninety hours in all, fifty-four of them worked on days that have come.
     */
    @Test public void theConstructedRosterAtEighteen() {
        MainActivity a = bare(18, 12, 180, 0);
        put(a, 0, 0, 0, 0);                                   // 12
        put(a, 1, 0, 0, 0);                                   // 12
        put(a, 2, 5, 0, 0);                                   // 6, the six-hour kind
        put(a, 3, 1, 0, ShiftStore.ST_LEAVE);                 // a night taken as leave, 12
        put(a, 4, 2, 0, 0);                                   // X, 24, worked
        put(a, 5, 0, 0, 0);                                   // 12, still ahead
        put(a, 6, 0, 0, ShiftStore.ST_ABSENT);                // 12, scheduled and not worked
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), day(a, 4));
        assertEquals("ninety hours on the roster", 90.0, g.planned, 0.0001);
        assertEquals("over eighteen: five units", 5.0, g.hu[0], 0.0001);
        assertEquals("fifty-four hours worked on days that have come", 3.0, g.huPast[0], 0.0001);
        assertEquals("180 hours at eighteen is ten units", 10.0, a.target(0).value(), 0.0001);
        assertEquals("a leave day is one shift at that hospital", 18, a.leaveHours(3, 0));
        assertEquals("a leave shift is the shift it replaced", 12, a.leaveHours(1, 0));
        assertEquals("an X is one and a third units at eighteen, printed as one decimal in his digits",
                "\u2066\u0661\u066B\u0663\u2069", DataLayer.unitNum(DataLayer.unitsOf(24, 18)));
    }

    /** The hero reads the attended units the aggregate already holds: it must not divide them by the unit again. */
    @Test public void theHeroReadsTheAttendedUnitsAsTheyAre() {
        MainActivity a = bare(18, 12, 180, 0);
        put(a, 0, 0, 0, 0);
        put(a, 1, 0, 0, 0);
        put(a, 2, 5, 0, 0);
        put(a, 3, 1, 0, ShiftStore.ST_LEAVE);
        put(a, 4, 2, 0, 0);
        put(a, 5, 0, 0, 0);
        put(a, 6, 0, 0, ShiftStore.ST_ABSENT);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), day(a, 4));
        TodayScreen t = (TodayScreen) a.screens[0];
        assertEquals("three units attended, not three divided by eighteen", 3.0, t.attendanceAt(g, 0).attended, 0.0001);
        assertEquals("180 hours at eighteen is a target of ten units", 10.0, t.attendanceAt(g, 0).target.value(), 0.0001);
    }

    /** The same seven entries at a twelve hour hospital: the same hours are worth a different count. */
    @Test public void theConstructedRosterAtTwelve() {
        MainActivity a = bare(12, 12, 180, 0);
        put(a, 0, 0, 0, 0);
        put(a, 1, 0, 0, 0);
        put(a, 2, 5, 0, 0);
        put(a, 3, 1, 0, ShiftStore.ST_LEAVE);
        put(a, 4, 2, 0, 0);
        put(a, 5, 0, 0, 0);
        put(a, 6, 0, 0, ShiftStore.ST_ABSENT);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), day(a, 4));
        assertEquals("over twelve: seven and a half units", 7.5, g.hu[0], 0.0001);
        assertEquals("four and a half worked", 4.5, g.huPast[0], 0.0001);
        assertEquals("180 hours at twelve is fifteen units", 15.0, a.target(0).value(), 0.0001);
    }

    /**
     * His December, as the roster he exported carries it: صيدناوي on the first, second, seventh, eighth, ninth,
     * tenth, fifteenth, sixteenth, seventeenth, twenty-second, twenty-third, twenty-fourth, twenty-ninth,
     * thirtieth and thirty-first, with the second and the seventh taken as leave; الجوي with X on the fourth,
     * seventh, fourteenth, twenty-first, twenty-fifth and twenty-eighth and BC on the fifth, eleventh, twelfth,
     * eighteenth, nineteenth and twenty-sixth.
     */
    @Test public void hisDecember() {
        MainActivity a = bare(12, 12, 180, 204);
        for (int d : new int[]{0, 1, 6, 7, 8, 9, 14, 15, 16, 21, 22, 23, 28, 29, 30})
            put(a, d, 1, 0, (d == 1 || d == 6) ? ShiftStore.ST_LEAVE : 0);
        for (int d : new int[]{3, 6, 13, 20, 24, 27}) put(a, d, 2, 1, 0);
        for (int d : new int[]{4, 10, 11, 17, 18, 25}) put(a, d, 9, 1, 0);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), day(a, 9));   // through the tenth
        assertEquals("fifteen night shifts at صيدناوي, two of them leave", 15.0, g.hu[0], 0.0001);
        assertEquals("six X and six BC at الجوي is twenty-one units", 21.0, g.hu[1], 0.0001);
        assertEquals("four night shifts attended at صيدناوي", 4.0, g.huPast[0], 0.0001);
        assertEquals("X, BC and X attended at الجوي", 5.5, g.huPast[1], 0.0001);
        // and the two are never added: 4 and 5.5 above are the only form any screen prints them in
        assertEquals("the month's planned hours", 432.0, g.planned, 0.0001);
        assertEquals("leave is not attended: 48 + 66 hours, not 72 + 84", 114.0, g.done, 0.0001);
        assertEquals("180 hours at twelve is a target of fifteen", 15.0, a.target(0).value(), 0.0001);
        assertEquals("204 hours at twelve is a target of seventeen", 17.0, a.target(1).value(), 0.0001);
        assertEquals("two leave days on the roster", 2, g.leaveCnt);
    }
}
