package com.marwan.shifts;

import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * His decision Q-1: the text he shares speaks in shifts, the way he counts them, not in hours. Before this the
 * per-hospital line printed «١٥ س / ١٧ س», which is a figure about the clock rather than about his target.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ShareTextTest {

    static MainActivity oneHospital(int unit) {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", unit).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void theSharedLineCountsShiftsNotHours() {
        MainActivity a = oneHospital(12);
        String line = a.shareLine(12, 17, true);   // twelve counted shifts of a target of seventeen
        assertTrue("the count is in shifts: " + line, line.contains(Loc.s(R.string.unit_shift_many)) || line.contains(Loc.s(R.string.unit_shift_few)) || line.contains(Loc.s(R.string.unit_shift_1)));
        assertFalse("and no hours marker is left in it: " + line, line.contains(Loc.s(R.string.s285)));
        assertTrue("what he has comes first: " + line, line.startsWith(a.shiftsCount(12)));
        assertTrue("then the target, in shifts: " + line, line.endsWith(a.shiftsCount(17)));
    }

    @Test public void aHospitalWithNoTargetPrintsOnlyWhatHeHas() {
        MainActivity a = oneHospital(24);
        String line = a.shareLine(2, 0, false);                   // two counted shifts and no target
        assertEquals(a.shiftsCount(2), line);
        assertFalse("no separator without a target: " + line, line.contains(" / "));
    }

    /**
     * A rostered day marked leave still counts on its hospital in the shared text, the same number the screen shows.
     * The text used to walk the month itself and drop those days, so it printed fewer shifts than the app. This
     * proves the difference on the seeded month, which carries a shift taken as leave and an absence.
     */
    @Test public void aRosteredLeaveDayCountsInTheSharedLine() {
        MainActivity a = StatsAgreementTest.seeded();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        // what the old walk printed at hospital 0: only the days that are neither leave nor absence
        double withoutLeave = 0;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            for (int[] x : a.shiftsOnL("d_", a.key(c))) {
                if (x.length < 2 || x[1] != 0 || ShiftStore.off(x[0])) continue;
                int st = x.length > 2 ? x[2] : 0;
                if (ShiftStore.isLeave(st) || ShiftStore.isAbsent(st)) continue;
                withoutLeave += DataLayer.unitsOf(ExportLayer.hoursOf(x, a.unitOf(0)), a.unitOf(0));
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        assertTrue("the seeded month carries leave at this hospital, so the two numbers differ",
                g.hu[0] > withoutLeave + 0.0001);
        String expected = a.shiftsCount(g.hu[0])
                + (a.target(0).isSet() ? " / " + a.shiftsCount(a.target(0).value()) : "");
        assertEquals("the shared line prints the counted number, leave included",
                expected, a.shareLine(g.hu[0], a.target(0).value(), a.target(0).isSet()));
    }
}
