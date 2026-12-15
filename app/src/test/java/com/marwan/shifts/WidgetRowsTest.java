package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/** The widget's three rows, picked from a roster map. Synthetic data only. */
public class WidgetRowsTest {

    private static void put(Map<String, List<int[]>> m, Calendar c, int[] shift) {
        String k = DataLayer.key(c);
        List<int[]> l = m.get(k);
        if (l == null) { l = new ArrayList<int[]>(); m.put(k, l); }
        l.add(shift);
    }

    @Test public void todayNextAndAfterSkipOffAndLeaveDays() {
        Map<String, List<int[]>> m = new HashMap<String, List<int[]>>();
        Calendar today = new GregorianCalendar(2026, Calendar.DECEMBER, 15);
        Calendar d = (Calendar) today.clone();
        put(m, d, new int[] {0, 0, 0, 0});                       // today: day shift
        d.add(Calendar.DAY_OF_MONTH, 1);
        put(m, d, new int[] {1, 1, 0, 0});                       // next: night, second hospital
        d.add(Calendar.DAY_OF_MONTH, 1);
        put(m, d, new int[] {3, 0, 0, 0});                       // off: skipped
        d.add(Calendar.DAY_OF_MONTH, 1);
        put(m, d, new int[] {5, 0, ShiftStore.ST_LEAVE, 0});     // leave: skipped
        d.add(Calendar.DAY_OF_MONTH, 1);
        put(m, d, new int[] {2, 0, 0, 0});                       // after: X

        ShiftWidget.Day[] rows = ShiftWidget.rows(m, today, 12 * 60);
        assertEquals(3, rows.length);
        assertEquals(15, rows[0].date.get(Calendar.DAY_OF_MONTH));
        assertEquals(1, rows[0].shifts.size());
        assertEquals(16, rows[1].date.get(Calendar.DAY_OF_MONTH));
        assertEquals(1, rows[1].shifts.get(0)[0]);
        assertEquals(19, rows[2].date.get(Calendar.DAY_OF_MONTH));
        assertEquals(2, rows[2].shifts.get(0)[0]);
    }

    @Test public void twoShiftsOnOneDayStayOnThatRow() {
        Map<String, List<int[]>> m = new HashMap<String, List<int[]>>();
        Calendar today = new GregorianCalendar(2026, Calendar.DECEMBER, 15);
        Calendar d = (Calendar) today.clone();
        d.add(Calendar.DAY_OF_MONTH, 1);
        put(m, d, new int[] {0, 0, 0, 0});
        put(m, d, new int[] {6, 1, 0, 0});
        ShiftWidget.Day[] rows = ShiftWidget.rows(m, today, 12 * 60);
        assertEquals(2, rows[1].shifts.size());
        assertNull(rows[2]);
    }

    @Test public void emptyRosterGivesEmptyDaysAndNoRowsAfterToday() {
        Map<String, List<int[]>> m = new HashMap<String, List<int[]>>();
        Calendar today = new GregorianCalendar(2026, Calendar.DECEMBER, 15);
        ShiftWidget.Day[] rows = ShiftWidget.rows(m, today, 12 * 60);
        assertTrue(rows[0].shifts.isEmpty());
        assertNull(rows[1]);
        assertNull(rows[2]);
    }

    @Test public void nightStillRunningShowsOnTodaysRow() {
        Map<String, List<int[]>> m = new HashMap<String, List<int[]>>();
        Calendar today = new GregorianCalendar(2026, Calendar.DECEMBER, 15);
        Calendar y = (Calendar) today.clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        put(m, y, new int[] {1, 0, 0, 0});
        int end = ShiftStore.END_MIN[1];
        boolean runsAtSix = end > 1440 && 6 * 60 < end - 1440;
        ShiftWidget.Day[] rows = ShiftWidget.rows(m, today, 6 * 60);
        assertEquals(runsAtSix ? 1 : 0, rows[0].shifts.size());
    }
}
