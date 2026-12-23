package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A work track is part of the place it belongs to. Two surfaces summed only the hospital and left its track's shifts
 * out: the shared text printed them on the day lines and dropped them from the hospital line, and the earnings sheet's
 * lines stopped adding up to the total chip beside them. Both now fold the tracks in. Synthetic data only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TrackTotalsTest {

    static void day(MainActivity a, String key, int[]... shifts) {
        a.db().putRaw("d_" + key, ShiftStore.encode(Arrays.asList(shifts)));
    }

    /** One paid hospital with a second track, and one twelve-hour day shift on each of the two records. */
    static MainActivity withTrack() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", 12).putString("rate_0", "500").commit();
        a.setPayType(0, DataLayer.PAY_SHIFT);
        int t = a.addTrack(0);
        assertTrue("the fixture needs a track", t > 0);
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        // the days are worked out from the period on the phone, never written into the test: a fixture pinned to
        // December passed for a month and then failed on the day the period rolled into January
        Calendar d0 = (Calendar) a.periodStart().clone();
        String k0 = a.key(d0);
        d0.add(Calendar.DAY_OF_MONTH, 1);
        String k1 = a.key(d0);
        day(a, k0, new int[]{0, 0, 0, 0});
        day(a, k1, new int[]{0, t, 0, 0});
        return a;
    }

    @Test public void theSharedLineGivesEachRecordItsOwnFigure() {
        MainActivity a = withTrack();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        int t = a.tracksOf(0).get(0);
        assertEquals("the hospital's own record holds one shift", 1.0, g.hu[0], 0.0001);
        assertEquals("and answers for it alone", 1.0, a.unitsAt(g, 0), 0.0001);
        assertEquals("the track answers for its own shift", 1.0, a.unitsAt(g, t), 0.0001);
        assertTrue("both are records the line can print", a.records().contains(0) && a.records().contains(t));
    }

    @Test public void theEarningsLinesAddUpToTheTotal() {
        MainActivity a = withTrack();
        Extras.St s = a.ex.stats();
        int t = a.tracksOf(0).get(0);
        assertEquals("the hospital's own hours are one shift", 12.0, a.ex.hoursAt(s, 0), 0.0001);
        assertEquals("and the track's own hours are its own", 12.0, a.ex.hoursAt(s, t), 0.0001);
        double[] e = a.ex.earn(s);
        double lines = a.ex.pay(a.ex.earnableAt(s, 0), 0) + a.ex.pay(a.ex.earnableAt(s, t), t);
        assertEquals("the total is what the lines price, each record once", e[0], lines, 0.001);
    }

    /**
     * The screens read one helper: Today, Insights, the calendar and the PDF all take a record's attendance from
     * Attendance.of, and since his decision of 23 Dec that is the record's own figure against its own target - the
     * hospital 10 of 10 and its track 6 of 6, never 16 of 16.
     */
    @Test public void everyScreenGivesEachRecordItsOwnFigure() {
        MainActivity a = withTrack();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        int t = a.tracksOf(0).get(0);
        a.sp.edit().putString("hs_0_" + a.key(a.periodStart()), "17/1")
                .putString("hs_" + t + "_" + a.key(a.periodStart()), "3/1").commit();
        Attendance own = Attendance.of(a, g, 0);
        assertEquals("the hospital answers for its own record", 1.0, own.roster, 0.0001);
        assertEquals("against its own target", 17.0, own.target.value(), 0.0001);
        Attendance track = Attendance.of(a, g, t);
        assertEquals("the track answers for its own record", 1.0, track.roster, 0.0001);
        assertEquals("against its own target", 3.0, track.target.value(), 0.0001);
    }

    /**
     * The month-over-month card walks a.records(), which is every hospital and then the tracks it holds: two rows
     * for a hospital that keeps a second track, each with its own figure.
     */
    @Test public void aTwoTrackHospitalIsTwoRowsInTheMonthCard() {
        MainActivity a = withTrack();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        int t = a.tracksOf(0).get(0);
        assertEquals("one place, two records", 2, a.records().size());
        assertEquals("the hospital's row holds its own shift", 1.0, a.unitsAt(g, 0), 0.0001);
        assertEquals("and the track's row its own", 1.0, a.unitsAt(g, t), 0.0001);
    }

    /**
     * The document prices each record on its own row, so a track is priced once - on its own line - and the rows add
     * up to the estimate's total.
     */
    @Test public void theDocumentPricesEachRecordOnce() {
        MainActivity a = withTrack();
        Extras ex = a.ex;
        Extras.St s = ex.stats();
        double document = 0;
        // the document's own loop: one row per record
        for (int h : a.records()) document += ex.pay(ex.earnableAt(s, h), h);
        assertEquals("the document's total is the estimate's total", ex.earn(s)[0], document, 0.001);
    }
}
