package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * The report's «في الروستر» column is the roster (reviewer H5).
 *
 * The column printed the base the money is priced on, which takes leave and absence out, so a month with one leave
 * printed 12 where Today said 15 for the same roster. The money keeps its base, under its own title.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReportRosterColumnTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }


    static MainActivity app() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ")
                .putInt("htu_0", 12).putString("rate", "400").commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        Calendar d = (Calendar) a.periodStart().clone();
        // three rostered shifts: two worked, one taken as leave
        a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
        d.add(Calendar.DAY_OF_MONTH, 1);
        a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
        d.add(Calendar.DAY_OF_MONTH, 1);
        a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 0, ShiftStore.ST_LEAVE, -1})));
        return a;
    }

    @Test public void theColumnIsTheRosterAndThePaidBaseIsItsOwn() {
        MainActivity a = app();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        Extras.St s = a.ex.stats();
        Attendance at = Attendance.of(a, g, 0);
        assertEquals("the fixture holds three in the roster", 3, at.roster, 1e-9);
        assertEquals("and two of them attended", 2, at.attended, 1e-9);
        String[] row = a.ex.pdfHospitalRow(g, s, 0, true);
        // the two cells are the counts themselves, written as the app writes a number: the row divided them by the
        // hospital's unit a second time and a month of fifteen shifts printed 1.3 (the third review, item 1). The
        // numbers are written out here rather than compared with the helper that writes them, so the test says what
        // the page shows.
        assertEquals("the row's roster cell is the roster, leave and all", "٣", row[1]);
        assertEquals("and its attended cell is the attended", "٢", row[2]);
        assertNotEquals("the paid base is a column of its own, not the roster", row[1], row[3]);
    }
}
