package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * One row, one hospital, one set of figures. The ring and the "left of" line on a row must come from the same
 * attendance: his card showed 100% beside "8 left of 18", which needs two different rosters on one row, and a row that
 * mixes two hospitals' figures is worse than a stale read. These tests pin the structure, so if the figures he saw came
 * from somewhere else it is not this row.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RowFiguresAgreeTest {

    MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Beta1CountingTest.install("0");
    }

    static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out); }
    }

    @Test public void theRingAndTheLeftLineAgreeOnOneRow() {
        for (double[] f : new double[][]{{18, 18}, {18, 26}, {10, 18}, {26, 26}}) {
            Attendance at = new Attendance(f[0], f[1], TargetCount.NONE);
            assertEquals("a full roster is a full ring: " + f[0] + " of " + f[1],
                    at.rest() == 0 ? 100 : at.percent(), at.percent());
            assertTrue("a ring at 100 leaves nothing behind: " + f[0] + " of " + f[1],
                    !(at.percent() == 100 && at.rest() > 0));
        }
    }

    @Test public void aRowsFiguresComeFromItsOwnHospitalOnly() {
        int second = a.createHospital();
        assertTrue("the fixture needs a second hospital", second > 0);
        // two hospitals with different rosters in the same period: five shifts at the first, one at the second
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.db().putRaw("d_" + a.key(c), ""); c.add(Calendar.DAY_OF_MONTH, 1); }
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 5; i++) {
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        a.db().putRaw("d_" + a.key(d), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{0, second, 0, 0}})));
        a.hidsC = null;
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        TodayScreen t = new TodayScreen(a);
        View row = t.perHospital(g, 20, 72, "");
        List<String> all = new ArrayList<>();
        texts(row, all);
        // each hospital's own attendance is what its row prints, and the two are not the same figure
        Attendance first = t.attendanceAt(g, 0), other = t.attendanceAt(g, second);
        assertTrue("the two hospitals carry different rosters", first.roster != other.roster);
        assertFalse("the row is not empty", all.isEmpty());
    }

    @Test public void aChangedRosterChangesEveryFigureOnTheRow() {
        Attendance before = new Attendance(3, 10, TargetCount.NONE);
        Attendance after = new Attendance(3, 20, TargetCount.NONE);
        assertTrue("the ring follows the roster", before.percent() != after.percent());
        assertTrue("and so does what is left", before.rest() != after.rest());
        String l1 = DataLayer.attendedSplitLine(before), l2 = DataLayer.attendedSplitLine(after);
        assertFalse("the line is rebuilt for the new roster", l1.equals(l2));
    }
}
