package com.marwan.shifts;

import java.util.Calendar;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The export's total and the story's total were two different sums over the same month: one counted a غياب at the
 * length of its shift and the other dropped it, so the sheet he sent and the picture he forwarded said different
 * numbers. One rule now decides, and this locks it to the figure the rest of the app counts.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class ExportTotalsTest {

    static double sum(MainActivity a, boolean plan) {
        double h = 0;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            for (int[] x : a.shiftsOnL("d_", a.key(c))) h += ExportLayer.totalHoursOf(x, plan);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return h;
    }

    static double absentHours(MainActivity a) {
        double h = 0;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            for (int[] x : a.shiftsOnL("d_", a.key(c)))
                if (ShiftStore.isAbsent(x.length > 2 ? x[2] : 0)) h += ExportLayer.hoursOf(x);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return h;
    }

    @Test public void theExportedPlanIsThePlannedHoursTheAppCounts() {
        MainActivity a = StatsAgreementTest.seeded();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        double plan = sum(a, true), worked = sum(a, false);
        assertTrue("the seeded month carries an absence, so the two totals really differ", absentHours(a) > 0);
        assertEquals("the plan the export draws is the planned hours the app counts", g.planned, plan, 0.0001);
        assertEquals("and the worked total leaves the absence out", g.planned - absentHours(a), worked, 0.0001);
    }

    @Test public void anAbsenceCountsInThePlanAndNotInTheWorkedHours() {
        int[] absent = {1, 0, ShiftStore.ST_ABSENT};
        assertEquals("the plan counts the shift that was scheduled", MainActivity.KIND_HOURS[1], ExportLayer.totalHoursOf(absent, true));
        assertEquals("nobody worked it, so the worked total adds nothing", 0, ExportLayer.totalHoursOf(absent, false));
        int[] leave = {0, 0, ShiftStore.ST_LEAVE};
        assertEquals("leave counts its own hours either way", MainActivity.LEAVE_H, ExportLayer.totalHoursOf(leave, true));
        assertEquals(MainActivity.LEAVE_H, ExportLayer.totalHoursOf(leave, false));
    }
}
