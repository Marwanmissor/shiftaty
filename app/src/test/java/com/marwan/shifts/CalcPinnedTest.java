package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

/**
 * The figures the app prints, pinned before the calculation moves into one class.
 *
 * The rule, in his words: the count is hours over that hospital's own shift unit, and the unit is 12, 18 or 24 and
 * nothing else. So at 12 a Day is 1.0, an X is 2.0, an AC is 1.5 and a six-hour A is 0.5; at 18 a Day is 0.667; at 24
 * a Day is 0.5. Leave and absence are marks on a rostered shift: they count in the roster and never as attended. An
 * off is not a shift. Each case seeds its own days and its own hospital, because the roster file outlives one
 * activity and two cases on the same days overwrite each other.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class CalcPinnedTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }


    private MainActivity a;

    /**
     * The roster file outlives the activity and the test class, so another class's days would land in this one's
     * hospitals and change the figures. Every case starts from an empty file.
     */
    @Before public void fresh() {
        TestClock.pin(TestClock.LATE_MONTH); RosterDb.reset(); }

    private MainActivity app() {
        if (a == null) {
            a = Robolectric.buildActivity(MainActivity.class).setup().get();
            a.sp.edit().clear().putString("hids", "0,1,2,3,4,5,6,7,8,9")
                    .putString("h0", "١٢").putInt("htu_0", 12)
                    .putString("h1", "١٨").putInt("htu_1", 18)
                    .putString("h2", "٢٤").putInt("htu_2", 24)
                    .putString("h3", "١٢-إجازة").putInt("htu_3", 12)
                    .putString("h4", "١٢-غياب").putInt("htu_4", 12)
                    .putString("h5", "١٢-X").putInt("htu_5", 12)
                    .putString("h6", "١٢-AC").putInt("htu_6", 12)
                    .putString("h7", "١٢-A").putInt("htu_7", 12)
                    .putString("h8", "١٢-BC").putInt("htu_8", 12)
                    .putString("h9", "١٢-القوات الجوية").putInt("htu_9", 12).apply();
            a.hidsC = null;
        }
        return a;
    }

    /** {@code n} shifts of one kind for one hospital, starting at its own day, so no two cases share a day. */
    private void seed(int hid, int firstDay, int n, int kind, int mark) {
        MainActivity a = app();
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, firstDay);
        for (int i = 0; i < n; i++) {
            a.db().putRaw("d_" + a.key(c),
                    ShiftStore.encode(java.util.Collections.singletonList(new int[]{kind, hid, mark, 0})));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /**
     * The same {@code n} shifts put in the way the paint tray puts them in: the calendar's own write, which is
     * putShift on the day's list and then saveShifts. Nothing here touches the stored string directly, so a case
     * can only come out right if the app's own writer and its own reader agree.
     */
    private void paint(int hid, int firstDay, int n, int kind) {
        MainActivity a = app();
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, firstDay);
        for (int i = 0; i < n; i++) {
            String k = a.key(c);
            java.util.List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, kind, hid);
            a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /** One attendance mark on the shifts painted at {@code firstDay}, through the same write the status button makes. */
    private void mark(int hid, int firstDay, int n, int kind, int bit) {
        MainActivity a = app();
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, firstDay);
        for (int i = 0; i < n; i++) {
            String k = a.key(c);
            java.util.List<int[]> l = a.shiftsOn(k);
            for (int q = 0; q < l.size(); q++) {
                int[] x = l.get(q);
                if (x[0] == kind && x[1] == hid)
                    l.set(q, new int[]{kind, hid, ShiftStore.toggle(x.length > 2 ? x[2] : 0, bit),
                            x.length > 3 ? x[3] : -1});
            }
            a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private Attendance at(int hid) {
        MainActivity a = app();
        return Attendance.of(a, PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today()), hid);
    }

    @Test public void atTwelveADayIsOneShift() {
        seed(0, 0, 7, 0, 0);
        assertEquals(7.0, at(0).roster, 0.0001);
        assertEquals(7.0, at(0).attended, 0.0001);
    }

    @Test public void atEighteenADayIsTwoThirds() {
        seed(1, 0, 6, 0, 0);
        assertEquals(6 * 12 / 18.0, at(1).roster, 0.0001);
    }

    @Test public void atTwentyFourADayIsAHalf() {
        seed(2, 0, 4, 0, 0);
        assertEquals(4 * 12 / 24.0, at(2).roster, 0.0001);
    }

    @Test public void anXIsTwentyFourHours() {
        seed(5, 0, 2, 2, 0);
        assertEquals("two 24-hour X shifts are four shifts of 12", 4.0, at(5).roster, 0.0001);
    }

    /** A six-hour A is half a shift at a twelve-hour hospital. Painted, not written into the file. */
    @Test public void aSixHourAIsHalfAShift() {
        paint(7, 0, 2, 5);
        assertEquals("two six-hour A shifts are one shift of twelve", 1.0, at(7).roster, 0.0001);
        assertEquals(1.0, at(7).attended, 0.0001);
    }

    /** An AC is A plus C: eighteen working hours, so one and a half shifts at a twelve-hour hospital. */
    @Test public void anAcIsEighteenHours() {
        paint(6, 3, 2, 8);
        assertEquals("two AC shifts are three shifts of twelve", 3.0, at(6).roster, 0.0001);
        assertEquals(3.0, at(6).attended, 0.0001);
    }

    /** An absent mark counts in the roster and never as attended, painted and marked the way the screen does it. */
    @Test public void anAbsentMarkIsInTheRosterAndNotAttended() {
        paint(4, 6, 2, 0);
        mark(4, 6, 2, 0, ShiftStore.ST_ABSENT);
        assertEquals("two absent shifts are in the roster", 2.0, at(4).roster, 0.0001);
        assertEquals("and none of them is attended", 0.0, at(4).attended, 0.0001);
    }

    /** A BC is the same eighteen hours as an AC, painted: his own month is six X and six BC. */
    @Test public void aBcIsEighteenHours() {
        paint(8, 12, 2, 9);
        assertEquals("two BC shifts are three shifts of twelve", 3.0, at(8).roster, 0.0001);
    }

    /** The Air Force month he named: six X and six BC, painted through the calendar, at a twelve-hour unit. */
    @Test public void hisAirForceMonthIsTwentyOne() {
        paint(9, 0, 6, 2);
        paint(9, 6, 6, 9);
        assertEquals("six X and six BC are twenty-one shifts of twelve", 21.0, at(9).roster, 0.0001);
        assertEquals(21.0, at(9).attended, 0.0001);
    }

    @Test public void aLeaveMarkIsInTheRosterAndNotAttended() {
        seed(3, 0, 3, 0, ShiftStore.ST_LEAVE);
        assertEquals("three leave shifts are in the roster", 3.0, at(3).roster, 0.0001);
        assertEquals("and none of them is attended", 0.0, at(3).attended, 0.0001);
    }

    @Test public void aTargetIsACountOfShiftsAndTheGapIsWhatIsLeft() {
        MainActivity a = app();
        seed(0, 0, 7, 0, 0);
        a.setTarget(0, TargetCount.parse("15"));
        Attendance at = at(0);
        assertEquals(15.0, at.target.value(), 0.0001);
        assertEquals("seven in the roster against fifteen", 8.0, at.gap(), 0.0001);
        assertEquals(-1, at.coverage());
    }

    @Test public void theUnitIsOneOfTheThreeTheAppOffers() {
        MainActivity a = app();
        a.setUnit(0, 15);
        assertEquals("15 is not a unit: the hospital keeps one of 12, 18 or 24", 12, a.unitOf(0));
    }
}
