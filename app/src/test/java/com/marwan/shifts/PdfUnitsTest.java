package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The PDF prints a hospital's shifts as the counts they are (the third review, item 1).
 *
 * Attendance hands the row its roster and attended as counts of shift units already. The row divided them by the
 * hospital's unit a second time, so fifteen shifts on a twelve-hour unit printed 1.3.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PdfUnitsTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0").putInt("htu_0", 12).commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        return a;
    }

    @Test public void fifteenShiftsPrintFifteen() {
        MainActivity a = app();
        // fifteen twelve-hour shifts in this period
        int made = 0;
        for (Calendar c = (Calendar) a.periodStart().clone(); !c.after(a.periodEnd()) && made < 15; c.add(Calendar.DAY_OF_MONTH, 1)) {
            String k = a.key(c);
            List<int[]> l = new ArrayList<>();
            l.add(new int[]{0, 0, ShiftStore.ST_EARLY});
            a.saveShifts(k, l);
            made++;
        }
        assertEquals("fifteen shifts were written", 15, made);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        Extras.St s = a.ex.stats();
        String[] row = a.ex.pdfHospitalRow(g, s, 0, false);
        Attendance at = Attendance.of(a, g, 0);
        assertEquals("the roster column is the count of units", DataLayer.unitNum(at.roster), row[1]);
        assertEquals("the roster is fifteen units, not fifteen twelfths", 15.0, at.roster, 0.0001);
        assertEquals("and it prints fifteen", MainActivity.ar(15), row[1]);
        assertEquals("the attended column too", DataLayer.unitNum(at.attended), row[2]);
    }
}
