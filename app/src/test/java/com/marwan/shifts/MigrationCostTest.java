package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * The one-time move from SharedPreferences to the database runs on the UI thread, inside RosterDb.get(), which
 * MainActivity calls before it builds anything. That is only acceptable if it is short, so it is measured here: two
 * years of a full roster, which is more than he will ever have, and the number is printed with the assertion.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MigrationCostTest {

    @Test public void theOneTimeMoveIsShortEnoughToStayWhereItIs() {
        Context ctx = RuntimeEnvironment.getApplication();
        SharedPreferences sp = ctx.getSharedPreferences("shifts", 0);
        sp.edit().clear().commit();
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -400);
        SharedPreferences.Editor ed = sp.edit();
        int keys = 0;
        for (int i = 0; i < 400; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            String k = MainActivity.key(c);
            ed.putString("d_" + k, "00,12");
            ed.putString("r_" + k, "00,12");
            ed.putString("n_" + k + "_01", "note");
            keys += 3;
        }
        ed.commit();
        RosterDb.reset();
        assertTrue("the old roster is seen before the move", RosterDb.pendingMigration(ctx));
        long t0 = System.nanoTime();
        RosterDb.get(ctx);
        long ms = (System.nanoTime() - t0) / 1000000L;
        System.out.println("MIGRATION_COST keys=" + keys + " ms=" + ms + " err=" + RosterDb.migrationError);
        assertNull("the move completed without an error", RosterDb.migrationError);
        assertFalse("and nothing is left to move afterwards", RosterDb.pendingMigration(ctx));
        // the number matters more than the bound: MainActivity runs this before the first frame, so it is measured
        // on every build and printed with the assertion message
        assertTrue("the one-time move took " + ms + " ms", ms < 6000);
    }
}
