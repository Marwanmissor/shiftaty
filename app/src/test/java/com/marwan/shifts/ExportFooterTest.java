package com.marwan.shifts;

import java.util.Calendar;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The export's footer row per hospital is built from that hospital's scheduled hours and its target, so it has to be
 * composed from the same two figures the screens use. The printed row itself is not asserted here: reading our own
 * PDF back would need a text extractor, and the numbers are the part worth pinning.
 *
 * It lives in its own class on purpose. Extras remembers period totals in a static map and the roster is kept in the
 * database, so a class that runs a dozen scenarios first can leave both holding a version of this month from before
 * it had any shifts in it. Alone, this reads the month it wrote.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExportFooterTest {

    static MainActivity month() {
        MainActivity a = ShotTest.open("ar", 1, true);
        a.periodOffset = -1;                       // a finished month, so nothing is still ahead of him
        for (Calendar c = (Calendar) a.periodStart().clone(); !c.after(a.periodEnd()); c.add(Calendar.DAY_OF_MONTH, 1)) {
            List<int[]> l = a.shiftsOnL("d_", a.key(c));
            l.clear();
            a.saveShifts(a.key(c), l);
        }
        return a;
    }

    /** Both hospitals worked on the same day: one save per day, because writing a day again replaces it. */
    static void twoHospitalsEveryDay(MainActivity a, int count) {
        for (int i = 0; i < count; i++) {
            Calendar c = (Calendar) a.periodStart().clone();
            c.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> l = a.shiftsOnL("d_", a.key(c));
            l.clear();
            l.add(new int[]{0, 0, 0});             // a day shift at صيدناوي
            l.add(new int[]{1, 1, 0});             // and a night shift at الجوي
            a.saveShifts(a.key(c), l);
        }
    }

    static void leave(MainActivity a, int day, int kind, int hosp) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, day);
        List<int[]> l = a.shiftsOnL("d_", a.key(c));
        l.clear();
        l.add(new int[]{kind, hosp, ShiftStore.ST_LEAVE});
        a.saveShifts(a.key(c), l);
    }

    @Test public void theFooterIsComposedFromTheScheduledHoursAndTheTarget() {
        MainActivity a = month();
        a.sp.edit().putInt("htl_0", 180).putInt("htu_0", 12)
                .putInt("htl_1", 204).putInt("htu_1", 12).commit();
        twoHospitalsEveryDay(a, 15);               // fifteen days, a day shift at one and a night at the other
        leave(a, 15, 1, 1);                        // and a sixteenth night at الجوي taken as leave

        Extras.St s = a.ex.stats();
        assertEquals("the first hospital's scheduled hours", 180.0, s.hh[0], 0.0001);
        assertEquals("its target in units", 15.0, DataLayer.unitsOf(a.hTarget(0), a.unitOf(0)), 0.0001);
        assertEquals("so its row reads fifteen of fifteen", 15.0, s.hh[0] / a.unitOf(0), 0.0001);

        assertEquals("the second hospital's hours carry its leave day", 192.0, s.hh[1], 0.0001);
        assertEquals("sixteen units against a target of seventeen", 16.0, s.hh[1] / a.unitOf(1), 0.0001);
        assertEquals("and that target", 17.0, DataLayer.unitsOf(a.hTarget(1), a.unitOf(1)), 0.0001);

        assertEquals("the month those rows add up to", 372.0, s.planned, 0.0001);
        assertEquals("thirty one entries on the roster", 31, s.shifts);

        // the same month read by the screens has to give the same figures, or the row would print a number he
        // never saw anywhere in the app
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("the screens agree on the first hospital", g.hh[0], s.hh[0], 0.0001);
        assertEquals("and on the second", g.hh[1], s.hh[1], 0.0001);
        assertEquals("and on the month", g.planned, s.planned, 0.0001);
    }
}
