package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

/**
 * The widget reads forty-five days of roster and builds itself on the main thread of the receiver that asked for
 * it. That is only acceptable if it is cheap, so the cost is measured here rather than argued about: a number
 * settles whether it has to move off the thread.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class WidgetCostTest {

    @Test public void theFortyFiveDayReadAndTheWidgetBuildAreCheap() {
        Context ctx = RuntimeEnvironment.getApplication();
        SharedPreferences sp = ctx.getSharedPreferences("shifts", 0);
        sp.edit().clear().putString("hids", "1").putString("h0", "Cairo Hospital").commit();
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -2);
        for (int i = 0; i < 45; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            RosterDb.get(ctx).putDay("d", MainActivity.key(c), "00");
        }
        // warm up: the first call opens the database, which happens once in the life of the process
        Reminder.shiftsMap(ctx, sp, Calendar.getInstance(), 45);
        long t0 = System.nanoTime();
        java.util.Map<String, List<int[]>> m = Reminder.shiftsMap(ctx, sp, Calendar.getInstance(), 45);
        long readMs = (System.nanoTime() - t0) / 1000000L;
        long t1 = System.nanoTime();
        ShiftWidget.build(ctx);
        long buildMs = (System.nanoTime() - t1) / 1000000L;
        System.out.println("WIDGET_COST days=" + m.size() + " read_ms=" + readMs + " build_ms=" + buildMs);
        assertTrue("45 days read in " + readMs + " ms", readMs < 100);
        assertTrue("widget built in " + buildMs + " ms", buildMs < 250);
    }
}
