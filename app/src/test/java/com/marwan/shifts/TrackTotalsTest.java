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
        day(a, "2026-12-10", new int[]{0, 0, 0, 0});
        day(a, "2026-12-11", new int[]{0, t, 0, 0});
        return a;
    }

    @Test public void theSharedHospitalLineCountsItsTracksShifts() {
        MainActivity a = withTrack();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("the hospital's own record holds one shift", 1.0, g.hu[0], 0.0001);
        assertEquals("the line stands for the hospital and its track", 2.0, a.unitsAt(g, 0), 0.0001);
    }

    @Test public void theEarningsLinesAddUpToTheTotal() {
        MainActivity a = withTrack();
        Extras.St s = a.ex.stats();
        assertEquals("the hospital's own hours are one shift", 12.0, s.hh[0], 0.0001);
        assertEquals("the line's hours include the track", 24.0, a.ex.hoursAt(s, 0), 0.0001);
        double[] e = a.ex.earn(s);
        assertEquals("the total is what the one line prices", a.ex.pay(a.ex.hoursAt(s, 0), 0), e[0], 0.001);
    }
}
