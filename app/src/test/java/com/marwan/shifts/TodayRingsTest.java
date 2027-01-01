package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

/**
 * Four hospitals with a second track keep their rings (reviewer M13).
 *
 * The card drew a ring per record as long as there were four records or fewer, so the fifth record - a track, not a
 * place - took every ring off the card at once. The four is a limit on hospitals; a track is not a hospital.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TodayRingsTest {

    private static MainActivity app(String hids, String tracks) {
        RosterDb.reset();
        Sync.OFF = true;
        // the rings are the meter of the look: look #1 Calm Glass draws a ring per record, and the plan's default look
        // AMOLED draws bars, so this fixture names the ring look instead of relying on the default
        MainActivity a = ShotTest.openShape("ar", UiKit.THEME_LIGHT, 0);
        a.sp.edit().clear().putString("hids", hids).putInt("roster", 1).commit();
        for (String x : hids.split(",")) {
            int h = ShiftStore.idOf(x.charAt(0));
            a.sp.edit().putString("h" + h, "مستشفى " + (h + 1)).putInt("htu_" + h, 12).putString("hrs" + h, "1").commit();
        }
        for (String t : tracks.split(",")) {
            if (t.length() == 0) continue;
            int id = Integer.parseInt(t.split(":")[0]), parent = Integer.parseInt(t.split(":")[1]);
            a.sp.edit().putInt("hp" + id, parent).putString("tn" + id, "تاني").putString("hrs" + id, "1").commit();
        }
        a.hidsC = null;
        return a;
    }

    /** One day shift in this period at every record, so every row has a roster to draw a ring for. */
    private static void shiftsEverywhere(MainActivity a) {
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new java.util.ArrayList<int[]>(), false); c.add(Calendar.DAY_OF_MONTH, 1); }
        List<int[]> l = a.shiftsOn(a.key(a.periodStart()));
        for (int h : a.records()) a.putShift(a.key(a.periodStart()), l, 0, h);
        a.saveShifts(a.key(a.periodStart()), l, false);
    }

    /** One meter per record: a ring in a ring theme, the shape's own bar in the others. */
    private static int rings(View v) {
        if (v instanceof Glass.Ring) return 1;
        if (v instanceof HospitalMeter.Bar) return 1;
        int n = 0;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += rings(g.getChildAt(i));
        }
        return n;
    }

    @Test public void fourHospitalsWithATrackStillDrawARingPerRow() {
        MainActivity a = app("0,1,2,3,4", "4:0");
        assertEquals("the fixture has four hospitals and one track", 5, a.records().size());
        assertEquals("and four hospitals", 4, a.hospitals().size());
        shiftsEverywhere(a);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today(), false);
        View card = new TodayScreen(a).perHospital(g, 15, 72, "hint");
        assertEquals("every record keeps its ring", 5, rings(card));
    }

    @Test public void aRosterWithOneHospitalAndATrackKeepsItsRings() {
        MainActivity a = app("0,1", "1:0");
        shiftsEverywhere(a);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today(), false);
        ViewGroup card = new TodayScreen(a).perHospital(g, 15, 72, "hint");
        assertEquals("both records have a ring", 2, rings(card));
        // a row per record, and in the bar shapes the meter rides under its row as a child of its own: the count is of
        // rows, which is what the sentence says
        int rows = 0;
        for (int i = 0; i < card.getChildCount(); i++) if (card.getChildAt(i) instanceof android.widget.LinearLayout) rows++;
        assertEquals("and the card drew a row per record", 2, rows);
    }
}
