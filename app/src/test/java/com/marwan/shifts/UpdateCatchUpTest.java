package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * A check that could not run for lack of network runs once when the network returns, and a connectivity change with
 * nothing owed buys no call. This is the behaviour he asked for on 25 December: check on its own, on open, and skip
 * quietly when there is no network, catching up when it comes back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class UpdateCatchUpTest {

    static final long NOW = 1_800_000_000_000L;
    Context app;
    SharedPreferences sp;

    @Before public void fresh() {
        Sync.OFF = true;                       // no test may reach the network
        app = RuntimeEnvironment.getApplication();
        sp = Sync.sp(app);
        sp.edit().clear().commit();
    }

    /** The state a skipped check leaves: the debt, and a successful check that is older than an hour. */
    static void owed(SharedPreferences sp, long lastOkAgo) {
        sp.edit().putBoolean(Sync.A_SKIP, true).putLong(Sync.A_AT, NOW - lastOkAgo).commit();
    }

    @Test public void aSkippedCheckRunsWhenTheNetworkComesBack() {
        owed(sp, 5 * 60 * 60 * 1000L);
        assertTrue("the debt is paid as soon as there is a connection", Sync.catchUpDue(sp, NOW, true));
    }

    @Test public void nothingIsOwedSoNothingRuns() {
        sp.edit().putLong(Sync.A_AT, NOW - 5 * 60 * 60 * 1000L).commit();
        assertFalse("a connectivity change with no skipped check buys no call", Sync.catchUpDue(sp, NOW, true));
    }

    @Test public void stillOfflineKeepsTheDebtAndStaysQuiet() {
        owed(sp, 5 * 60 * 60 * 1000L);
        assertFalse("no connection yet", Sync.catchUpDue(sp, NOW, false));
        assertTrue("and the debt is still there for when there is one", sp.getBoolean(Sync.A_SKIP, false));
    }

    @Test public void aRecentSuccessfulCheckIsNotRepeated() {
        owed(sp, 5 * 60 * 1000L);
        assertFalse("a check five minutes ago already answered", Sync.catchUpDue(sp, NOW, true));
        assertFalse("and the debt is dropped rather than left to fire later", sp.getBoolean(Sync.A_SKIP, false));
    }

    @Test public void aFlappingNetworkRunsItOnceAndNotInALoop() {
        owed(sp, 5 * 60 * 60 * 1000L);
        assertTrue("the first connection gain pays the debt", Sync.catchUp(app, sp, NOW, true));
        assertFalse("the debt is gone, so the next gain does nothing", Sync.catchUp(app, sp, NOW, true));
        // and a new debt inside the gap waits: one catch-up per quarter of an hour however often the phone reconnects
        owed(sp, 5 * 60 * 60 * 1000L);
        assertFalse("a second catch-up inside the gap is refused", Sync.catchUpDue(sp, NOW + 60_000L, true));
        assertTrue("and allowed once the gap has passed", Sync.catchUpDue(sp, NOW + Sync.CATCHUP_GAP_MS + 1, true));
    }
}
