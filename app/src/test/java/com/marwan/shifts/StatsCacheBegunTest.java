package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The stats cache key knows which of today's shifts have begun (reviewer item 3).
 *
 * The key carried the day, the period and the data version, but nothing about a shift starting. Stats opened at 07:50
 * therefore kept an 08:00 shift as not done for the rest of the day, while the ring beside it counted it from 08:00.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class StatsCacheBegunTest {

    @Before public void fresh() { RosterDb.reset(); }

    private MainActivity app() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void theMaskNamesTheShiftsThatHaveBegun() {
        MainActivity a = app();
        String k = a.key(a.today());
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{1, 0});   // the night shift, which starts at 20:00
        a.db().putRaw("d_" + k, ShiftStore.encode(l));
        a.render();
        int night = 1 << 1;
        int now = Extras.begunMask(a);
        boolean started = PeriodAgg.begunBy(a.today(), 1, System.currentTimeMillis());
        assertEquals("the mask follows the clock, not the day", started ? night : 0, now & night);
    }

    @Test public void theKeyChangesWhenAShiftBegins() {
        MainActivity a = app();
        String k = a.key(a.today());
        // a day shift, which began at 08:00, and a night shift that begins at 20:00
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{0, 0});
        a.db().putRaw("d_" + k, ShiftStore.encode(l));
        a.render();
        String before = Extras.stKey(a, 0);
        l.add(new int[]{1, 0});
        a.db().putRaw("d_" + k, ShiftStore.encode(l));
        a.render();
        String after = Extras.stKey(a, 0);
        // before 20:00 the night shift is not begun and the mask is unchanged; after it, the key moves. Either way
        // the key must name the started state rather than only the day.
        assertEquals("the key carries the started mask", after.endsWith(":" + Extras.begunMask(a)), true);
        if (!PeriodAgg.begunBy(a.today(), 1, System.currentTimeMillis())) {
            assertEquals("a shift that has not begun does not change the key", before, after);
        } else {
            assertNotEquals("a shift that has begun does", before, after);
        }
    }
}
