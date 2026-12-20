package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.Calendar;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class CalcProbe3Test {
    @Test public void probe() {
        // one hospital per case, so no case can overwrite another's days
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1,2,3")
                .putString("h0", "18").putInt("htu_0", 18)
                .putString("h1", "24").putInt("htu_1", 24)
                .putString("h2", "15leave").putInt("htu_2", 15)
                .putString("h3", "12night").putInt("htu_3", 12).apply();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 7; i++) {
            a.db().putRaw("d_" + a.key(c), ShiftStore.encode(java.util.Arrays.asList(
                    new int[][]{{0, 0, 0, 0}, {0, 1, 0, 0}})));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 3; i++) {
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(java.util.Arrays.asList(
                    new int[][]{{0, 2, ShiftStore.ST_LEAVE, 0}, {3, 3, 0, 0}})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        for (int h = 0; h < 4; h++) {
            Attendance at = Attendance.of(a, g, h);
            System.out.println("P3 h" + h + " unit=" + a.unitOf(h) + " attended=" + at.attended
                    + " roster=" + at.roster);
        }
        System.out.println("P3 hours18=" + (7 * 12) + " /18=" + (7 * 12 / 18.0)
                + " hours24=" + (7 * 12) + " /24=" + (7 * 12 / 24.0));
    }
}
