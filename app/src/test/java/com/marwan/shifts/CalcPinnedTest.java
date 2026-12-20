package com.marwan.shifts;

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

    private MainActivity a;

    private MainActivity app() {
        if (a == null) {
            a = Robolectric.buildActivity(MainActivity.class).setup().get();
            a.sp.edit().clear().putString("hids", "0,1,2,3,4,5,6,7")
                    .putString("h0", "١٢").putInt("htu_0", 12)
                    .putString("h1", "١٨").putInt("htu_1", 18)
                    .putString("h2", "٢٤").putInt("htu_2", 24)
                    .putString("h3", "١٢-إجازة").putInt("htu_3", 12)
                    .putString("h4", "١٢-غياب").putInt("htu_4", 12)
                    .putString("h5", "١٢-X").putInt("htu_5", 12)
                    .putString("h6", "١٢-AC").putInt("htu_6", 12)
                    .putString("h7", "١٢-A").putInt("htu_7", 12).apply();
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
