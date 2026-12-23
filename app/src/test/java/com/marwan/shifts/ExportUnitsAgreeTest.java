package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * One sum for a hospital and its tracks. ExportLayer.unitsAt added the roster columns itself while Attendance.of
 * added the same columns for every other screen, so the export could drift from the screens. It now asks Attendance,
 * and this holds the two together for a hospital whose second track carries shifts of its own.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExportUnitsAgreeTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    @Test public void theExportAndTheScreensCountAHospitalTheSameWay() {
        int track = a.addTrack(0);
        assertTrue("the track was made", track >= 0);
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 6; i++) {
            String k = a.key(d);
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, i % 2 == 0 ? 0 : track);
            a.saveShifts(k, l);
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        double export = a.unitsAt(g, 0);
        double screens = Attendance.of(a, g, 0).roster;
        assertEquals("the export counts what the screens count", screens, export, 0.0001);
        // his decision of 23 Dec: the hospital answers for its own record, and its track for its own, never the two
        // added together
        assertEquals("the hospital's own record, not the hospital plus its track", g.hu[0], export, 0.0001);
        int t = a.tracksOf(0).get(0);
        assertEquals("and the track's figure is the same on the export and on the screen",
                Attendance.of(a, g, t).roster, a.unitsAt(g, t), 0.0001);
        assertTrue("the track holds shifts of its own", g.hu[t] > 0);
    }
}
