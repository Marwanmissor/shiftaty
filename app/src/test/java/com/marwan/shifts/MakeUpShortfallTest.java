package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A leave he has to make up comes off the roster, so the shortfall grows by it.
 *
 * His example, and the rule his release plan chose: a target of 17, a roster of 15, and one of those days a leave he
 * owes. The owed day does not cover the target, so the roster that counts is fourteen and he is three short. The line
 * on every surface reads through the same call, so Today, the statistics, the calendar and the PDF move together.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MakeUpShortfallTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity app() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        a.setTarget(0, TargetCount.parse("17"));
        return a;
    }

    /** Fifteen day shifts, one of them a leave he owes. */
    static void seed(MainActivity a, boolean leaveOwed) {
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 15; i++) {
            // the day is a shift he took as leave, and the leave is one he owes: the status says leave, the flag says
            // it comes off what he still has to work
            int[] row = leaveOwed && i == 0
                    ? new int[]{0, 0, ShiftStore.ST_LEAVE, -1, ShiftStore.LEAVE_DEDUCTED}
                    : new int[]{0, 0, 0, 0};
            List<int[]> l = Arrays.asList(row);
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(l));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    static Attendance at(MainActivity a) {
        return Attendance.of(a, PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today()), 0);
    }

    @Test public void aLeaveHeOwesComesOffTheRosterSoTheShortfallGrows() {
        MainActivity a = app();
        seed(a, true);
        Attendance at = at(a);
        assertEquals("the roster is fifteen", 15.0, at.roster, 0.0001);
        assertEquals("one of them is a leave he owes", 1.0, at.deducted, 0.0001);
        assertEquals("the target still expects all seventeen", 17.0, at.expects(), 0.0001);
        assertEquals("the owed day does not cover the target: fourteen", 14.0, at.effectiveRoster(), 0.0001);
        assertEquals("so he is three short, not two", 3.0, at.gap(), 0.0001);
        String line = DataLayer.coverageLine(at);
        assertTrue("and the line says three: " + line, line.contains(DataLayer.shiftsCount(3)));
    }

    /** The note is silent until the deducted days put him under the target, then says the days and what is left. */
    @Test public void theLeaveNoteSpeaksOnlyWhenHeIsUnderTheTarget() {
        MainActivity a = app();
        seed(a, true);
        assertEquals(Loc.f(R.string.leave_short_line, DataLayer.daysWord(1), DataLayer.shiftsCount(3), Loc.num("17")),
                DataLayer.leaveShortLine(at(a)));
        a.setTarget(0, TargetCount.parse("14"));
        assertNull("fourteen still carry a target of fourteen", DataLayer.leaveShortLine(at(a)));
        seed(a, false);
        a.setTarget(0, TargetCount.parse("17"));
        assertNull("short, but not because of a deducted leave", DataLayer.leaveShortLine(at(a)));
    }

    /** With nothing owed, the figures are exactly what they were: the change only moves a case that has a make-up. */
    @Test public void withNothingOwedTheFiguresDoNotMove() {
        MainActivity a = app();
        seed(a, false);
        Attendance at = at(a);
        assertEquals("no leave owed", 0.0, at.deducted, 0.0001);
        assertEquals("seventeen expected", 17.0, at.expects(), 0.0001);
        assertEquals("two short", 2.0, at.gap(), 0.0001);
    }
}
