package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The order dependency, made to show itself. Twenty rounds in one JVM, in a shuffled order, of the two things the
 * attendance family does: a round that holds the date and one that reads the real clock. If holding the date leaks,
 * the round after it counts a shift on «today» as not begun - which is the failure that appeared once in CI and would
 * not reproduce on its own.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ClockLeakLoopTest {

    private static MainActivity open() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12)
                .putInt("st_0", 0).commit();
        a.hidsC = null;
        MainActivity.applyTimes(a.sp);
        return a;
    }

    /** Today's day shift, no answer: attended once the shift has begun. */
    private static void paintAndCheck(MainActivity a, String round) {
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals(round + ": a shift that has begun on today counts as attended",
                1.0, Attendance.of(a, g, 0).attended, 0.0001);
    }

    @Test public void twentyRoundsInAShuffledOrder() {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < 20; i++) order.add(i % 2);
        Collections.shuffle(order, new Random(20261226L));
        for (int round = 0; round < order.size(); round++) {
            boolean held = order.get(round) == 0;
            try {
                // the suite starts on a still date, so the round that is not held clears it and the held round keeps it
                if (held) TestClock.pin(TestClock.MID_MONTH); else TestClock.real();
                MainActivity a = open();
                paintAndCheck(a, "round " + round + (held ? " (held date)" : " (real clock)"));
            } finally {
                TestClock.pin(TestClock.MID_MONTH);
            }
        }
        assertEquals("no round left the clock on its own date: it is back to the suite's still date",
                TestClock.MID_MONTH, PeriodAgg.NOW);
    }
}
