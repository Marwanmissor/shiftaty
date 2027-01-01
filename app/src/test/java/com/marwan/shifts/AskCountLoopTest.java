package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The length a count reads, and who may rewrite it. KIND_HOURS is a static that applyTimes rewrites, and the
 * reminder's refreshAll calls applyTimes from its own thread with a prefs instance that is not the screen's own.
 * Twenty rounds in one JVM, in a shuffled order, of the counting scenario the suite has now failed three times on:
 * one leave day on a day shift, whose roster must read one, never two.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AskCountLoopTest {
    @After public void realClockAgain() { TestClock.real(); }
    @Rule public final TestRule noLeak = TestClock.noLeak();

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(a.getApplication()).grantPermissions("android.permission.POST_NOTIFICATIONS");
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12)
                .putBoolean("askShift", true).putInt("st_0", 0).commit();
        a.hidsC = null;
        MainActivity.applyTimes(a.sp);
        return a;
    }

    /** The day the suite fails on: a day shift answered from the notification, then changed to leave on the screen. */
    private void answerThenTakeLeave(MainActivity a) {
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        Reminder.markShift(a, k, 0, 0, ShiftStore.ST_EARLY);
        a.qk.toggleStatus(a.today(), k, 0, 0, ShiftStore.ST_LEAVE);
    }

    @Test public void twentyRoundsWhereAnotherThreadRewritesTheLengths() {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < 20; i++) order.add(i % 2);
        Collections.shuffle(order, new Random(20270101L));
        int bad = 0;
        for (int round = 0; round < order.size(); round++) {
            boolean rewritten = order.get(round) == 0;
            TestClock.pin(TestClock.MID_MONTH);
            MainActivity a = open();
            answerThenTakeLeave(a);
            int was = MainActivity.KIND_HOURS[0];
            try {
                // another thread's applyTimes, with a prefs instance that still holds twenty-four hours for the day
                // shift: the reminder's refreshAll runs on its own thread and rewrites this same static
                if (rewritten) MainActivity.KIND_HOURS[0] = 24;
                PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
                double roster = Attendance.of(a, g, 0).roster;
                if (Math.abs(roster - 1.0) > 0.0001) {
                    bad++;
                    System.out.println("ROUND " + round + (rewritten ? " rewritten" : " clean")
                            + " roster=" + roster + " hours0=" + MainActivity.KIND_HOURS[0]
                            + " unit0=" + a.unitOf(0)
                            + " day=" + RosterDb.get(a).getDay("d", a.key(a.today())));
                }
            } finally {
                MainActivity.KIND_HOURS[0] = was;
                TestClock.real();
            }
        }
        assertEquals("rounds where one leave day counted as more than one", 0, bad);
    }
}
