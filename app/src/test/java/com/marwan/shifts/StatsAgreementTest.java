package com.marwan.shifts;

import java.util.Calendar;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The period totals are shown on three screens from two aggregators (PeriodAgg for the rings and bars,
 * Extras.St for the stats card). They must agree on every figure, so this locks them together on a
 * seeded month that carries halves, a leave day, a shift taken as leave, and an absence.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class StatsAgreementTest {

    /** One month: D, N, a half A, a half B, an X, a leave day, a shift taken as leave, an absence, and offs. */
    static MainActivity seeded() {
        MainActivity a = ShotTest.open("ar", 1, true);
        Calendar c = (Calendar) a.periodStart().clone();
        int[] kinds = {0, 1, 5, 6, 2, 4, 0, 0, 3, 7, 8, 1};
        int i = 0;
        while (!c.after(a.periodEnd())) {
            String k = a.key(c);
            int kind = kinds[i % kinds.length];
            int hosp = i % 2;
            List<int[]> l = a.shiftsOnL("d_", k);
            l.clear();
            l.add(new int[]{kind, hosp});
            a.saveShifts(k, l);
            if (i == 6) { int[] x = l.get(0); x = new int[]{x[0], x[1], ShiftStore.ST_LEAVE}; l.set(0, x); a.saveShifts(k, l); }
            if (i == 7) { int[] x = l.get(0); x = new int[]{x[0], x[1], ShiftStore.ST_ABSENT}; l.set(0, x); a.saveShifts(k, l); }
            c.add(Calendar.DAY_OF_MONTH, 1);
            i++;
        }
        return a;
    }

    @Test public void bothAggregatorsAgree() {
        MainActivity a = seeded();
        Calendar ps = a.periodStart(), pe = a.periodEnd(), td = a.today();
        PeriodAgg g = PeriodAgg.of(a, ps, pe, td);
        Extras.St s = a.ex.stats();

        assertEquals("planned hours", g.planned, s.planned, 0.0001);
        assertEquals("worked hours", g.done, s.done, 0.0001);
        for (int h = 0; h < 10; h++) {
            assertEquals("hospital " + h + " hours", g.hh[h], s.hh[h], 0.0001);
            assertEquals("hospital " + h + " worked", g.hd[h], s.hd[h], 0.0001);
        }
        assertEquals("shifts counted", g.cnt, s.shifts);
        assertEquals("leave counted", g.leaveCnt, s.leave);
        assertEquals("absent counted", g.absentCnt, s.absent);
    }

    @Test public void perHospitalHoursSumToThePeriod() {
        MainActivity a = seeded();
        Extras.St s = a.ex.stats();
        double sum = 0;
        for (int h = 0; h < 10; h++) sum += s.hh[h];
        // a leave marked on an off day belongs to no hospital; a scheduled shift taken as leave stays on its hospital
        assertEquals("only leave on an off day drops out of the per-hospital hours",
                s.planned - sum, 12.0 * leaveOnOffDays(a), 0.0001);
    }

    /** Days of the seeded month that are leave on an off day, which belongs to no hospital. */
    static int leaveOnOffDays(MainActivity a) {
        int n = 0;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            for (int[] x : a.shiftsOnL("d_", a.key(c)))
                if (ShiftStore.off(x[0]) && ShiftStore.isLeave(x.length > 2 ? x[2] : 0)) n++;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return n;
    }

    @Test public void halvesStayHalves() {
        assertEquals("A and B are six hour shifts", 6, MainActivity.KIND_HOURS[5]);
        assertEquals(6, MainActivity.KIND_HOURS[6]);
        assertEquals("AC is a full shift", 12, MainActivity.KIND_HOURS[7]);
        assertEquals("BC is a shift and a half", 18, MainActivity.KIND_HOURS[8]);

        // a fraction prints with the Arabic decimal separator, a whole number prints without one
        assertTrue("6.5 hours: " + a0().duAt(6.5, 0), a0().duAt(6.5, 0).contains("\u066B"));
        assertFalse("a whole number carries no fraction: " + a0().duAt(12, 0), a0().duAt(12, 0).contains("\u066B"));
    }

    /** One six hour shift on the first day of the period is six hours, not a rounded twelve. */
    @Test public void oneHalfShiftCountsSix() {
        MainActivity a = a0();
        String k = a.key(a.periodStart());
        List<int[]> l = a.shiftsOnL("d_", k);
        l.clear();
        l.add(new int[]{5, 0});
        a.saveShifts(k, l);
        Extras.St s = a.ex.stats();
        assertEquals(6.0, s.planned, 0.0001);
        assertEquals(6.0, s.hh[0], 0.0001);
        assertEquals(1, s.hcnt[0]);
        assertEquals("six hours is half a shift", "\u2066\u0660\u066B\u0665\u2069", a.duNumAt(s.planned, 0));
        assertEquals("BC is a shift and a half", "\u2066\u0661\u066B\u0665\u2069", a.duNumAt(18, 0));
    }

    static MainActivity a0() {
        MainActivity a = ShotTest.open("ar", 1, true);
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            a.saveShifts(a.key(c), new java.util.ArrayList<int[]>());
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return a;
    }
}
