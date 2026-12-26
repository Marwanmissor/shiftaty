package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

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
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();

    @Before public void fresh() { RosterDb.reset(); }

    private MainActivity app() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    /** The mask field of a stats key: the key is delta:offset:startDay:dataVer:date:mask. */
    static int maskIn(String key) { return Integer.parseInt(key.substring(key.lastIndexOf(':') + 1)); }

    /** The clock this case runs at: an hour of today, so the rule is checked on both sides of a start, not at
     *  whatever hour the suite happens to reach it. */
    static long at(MainActivity a, int hour) { return InsightsCardTest.at(a, hour); }

    @org.junit.After public void realClock() { PeriodAgg.NOW = 0; }

    @Test public void theMaskNamesTheShiftsThatHaveBegun() {
        MainActivity a = app();
        String k = a.key(a.today());
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{1, 0});   // the night shift, which starts at 20:00
        a.db().putRaw("d_" + k, ShiftStore.encode(l));
        a.render();
        int night = 1 << 1;
        PeriodAgg.NOW = at(a, 12);
        assertEquals("before its start the night is not in the mask", 0, Extras.begunMask(a) & night);
        PeriodAgg.NOW = at(a, 21);
        assertEquals("after its start it is", night, Extras.begunMask(a) & night);
    }

    @Test public void theKeyChangesWhenAShiftBegins() {
        MainActivity a = app();
        String k = a.key(a.today());
        // a day shift, which began at 08:00, and a night shift that begins at 20:00
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{0, 0});
        a.db().putRaw("d_" + k, ShiftStore.encode(l));
        a.render();
        PeriodAgg.NOW = at(a, 12);
        String before = Extras.stKey(a, 0);
        l.add(new int[]{1, 0});
        a.db().putRaw("d_" + k, ShiftStore.encode(l));
        a.render();
        String after = Extras.stKey(a, 0);
        // the whole key cannot be compared: writing the shift bumps the data version, so the two keys differ
        // whatever the mask does. What the case is about is the mask field, and that is what is read here.
        assertEquals("the key carries the started mask", Extras.begunMask(a), maskIn(after));
        assertEquals("a shift that has not begun does not change the mask", maskIn(before), maskIn(after));
        assertTrue("and the night is not in it yet", (maskIn(before) & (1 << 1)) == 0);
        PeriodAgg.NOW = at(a, 21);
        assertEquals("a shift that has begun does change it", 1 << 1, maskIn(Extras.stKey(a, 0)) & (1 << 1));
    }
}
