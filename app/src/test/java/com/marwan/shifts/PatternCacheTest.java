package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The learned pattern is kept for its month until the roster changes (the fifth review, item 7).
 *
 * The card asked for the pattern on every draw, and learning walks three months day by day and then searches for
 * the cycle. The answer is the same until an edit, so the second ask returns the first answer, and an edit gives a
 * new one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PatternCacheTest {

    private static final int DAY = 0, NIGHT = 1;
    /** Day, night, off, night, day: off days are simply absent from the roster. */
    private static final int[] CYCLE = {DAY, NIGHT, -1, NIGHT, DAY};

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hk0", 0)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hk1", 1).commit();
        a.hidsC = null;
        // ninety one days of the cycle, ending the day before the month he is looking at
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, -91);
        for (int i = 0; i < 91; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            int kind = CYCLE[i % CYCLE.length];
            if (kind < 0) continue;
            String k = a.key(c);
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, kind, kind == DAY ? 0 : 1);
            a.saveShifts(k, l);
        }
        return a;
    }

    @Test public void theSecondAskIsTheFirstAnswer() {
        MainActivity a = open();
        CalendarScreen cs = new CalendarScreen(a);
        PatternLearn.Result r1 = cs.learn(a.today(), a.periodStart());
        assertNotNull("the roster repeats a cycle, so there is an answer to keep", r1);
        PatternLearn.Result r2 = cs.learn(a.today(), a.periodStart());
        assertSame("the second ask does not walk the window again", r1, r2);
    }

    @Test public void anEditGivesANewAnswer() {
        MainActivity a = open();
        CalendarScreen cs = new CalendarScreen(a);
        PatternLearn.Result r1 = cs.learn(a.today(), a.periodStart());
        assertNotNull("there is an answer to keep", r1);
        Calendar first = (Calendar) a.periodStart().clone();
        String k = a.key(first);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, NIGHT, 1);
        a.saveShifts(k, l);
        PatternLearn.Result r2 = cs.learn(a.today(), a.periodStart());
        assertNotSame("the edit makes the old answer stale", r1, r2);
        assertEquals("and the cache did not eat the new one", true, DataLayer.dataVer > 0);
    }
}
