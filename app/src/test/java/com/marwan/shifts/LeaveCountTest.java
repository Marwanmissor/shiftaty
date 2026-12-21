package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * His two examples, on the rule he settled: a rostered shift taken as leave stays counted in the month total, stays
 * marked leave, and the target does not drop - neither for the night at Sednaoui nor for the 24-hour X at the Air
 * Force, which is two shifts of twelve and is still owed. The leave day stays in the roster and is never attendance.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class LeaveCountTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putInt("htu_0", 12)
                .putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
    }

    /** One shift of a kind on the first day of the period, marked leave, with or without the make-up flag. */
    private void leaveDay(int hid, int kind, boolean deducted) {
        Calendar c = (Calendar) a.periodStart().clone();
        String k = a.key(c);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, hid);
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] == kind && x[1] == hid)
                l.set(i, new int[]{kind, hid, ShiftStore.ST_LEAVE, -1, deducted ? ShiftStore.LEAVE_DEDUCTED : ShiftStore.LEAVE_COUNTED});
        }
        a.saveShifts(k, l);
    }

    private Attendance at(int hid) {
        return Attendance.of(a, PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today()), hid);
    }

    @Test public void aLeaveHeDoesNotHaveToMakeUpLeavesTheTargetAlone() {
        a.setTarget(0, TargetCount.parse("17"));
        leaveDay(0, 1, false);   // a night at Sednaoui, taken as leave
        Attendance at = at(0);
        assertEquals("the target is untouched", 17.0, at.expects(), 0.0001);
        assertEquals("the day is still in the roster", 1.0, at.roster, 0.0001);
        assertEquals("and it is not attendance", 0.0, at.attended, 0.0001);
    }

    @Test public void aLeaveHeMustMakeUpStaysCountedAndTheTargetStaysPut() {
        a.setTarget(1, TargetCount.parse("17"));
        leaveDay(1, 2, true);    // a 24-hour X at the Air Force, taken as leave
        Attendance at = at(1);
        assertEquals("the target does not drop: the day is still owed", 17.0, at.expects(), 0.0001);
        assertEquals("the day is still in the roster", 2.0, at.roster, 0.0001);
        assertEquals("and it is not attendance", 0.0, at.attended, 0.0001);
        assertEquals("the make-up is still recorded as owed", 2.0, at.deducted, 0.0001);
    }

    @Test public void withoutTheFlagNothingMoves() {
        a.setTarget(1, TargetCount.parse("17"));
        Attendance before = at(1);
        assertEquals("no leave, no deduction", 17.0, before.expects(), 0.0001);
        assertEquals("and the pinned figures are where they were", 0.0, before.roster, 0.0001);
    }
}
