package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * The catch-up job exists only while a check is owed.
 *
 * The first version hung off a manifest CONNECTIVITY_CHANGE receiver, which the platform has not delivered to a
 * manifest receiver since apps targeted 24. The second was a periodic job, which would wake the process every quarter
 * of an hour for the life of the install to find nothing to do. It is a one-shot booked when a debt is registered,
 * with a minimum latency so a job that finishes cannot book itself straight back in.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NetJobScheduleTest {

    private Context c;

    @Before public void fresh() { RosterDb.reset(); Sync.OFF = true; c = RuntimeEnvironment.getApplication(); }

    static JobInfo job(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        List<JobInfo> all = js.getAllPendingJobs();
        for (JobInfo j : all) if (j.getId() == NetJob.ID) return j;
        return null;
    }

    /** Nothing owed, nothing booked: no job waking the phone to find no work. */
    @Test public void noDebtNoJob() {
        assertNull("nothing is booked until a check is owed", job(c));
    }

    /** A check that could not run for lack of a network books exactly one job, for when there is one. */
    @Test public void aDebtBooksOneJobThatWaitsForANetwork() {
        android.content.SharedPreferences sp = Sync.sp(c);
        sp.edit().putBoolean(Sync.A_SKIP, true).putString(Sync.A_TAG, "v9.9.9").commit();
        NetJob.schedule(c);
        JobInfo j = job(c);
        assertNotNull("the owed check is booked", j);
        assertEquals("and it waits for a network rather than a clock", JobInfo.NETWORK_TYPE_ANY, j.getNetworkType());
        assertFalse("it is a one-shot, not a periodic wake-up", j.isPeriodic());
        assertEquals("with the catch-up's own gap before it runs", Sync.CATCHUP_GAP_MS, j.getMinLatencyMillis());
        assertTrue("and it survives a reboot", j.isPersisted());

        // booking it twice is still one job
        NetJob.schedule(c);
        int n = 0;
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        for (JobInfo x : js.getAllPendingJobs()) if (x.getId() == NetJob.ID) n++;
        assertEquals("one job, not two", 1, n);
    }

    /** The debt paid, the job gone. */
    @Test public void payingTheDebtTakesTheJobAway() {
        android.content.SharedPreferences sp = Sync.sp(c);
        sp.edit().putBoolean(Sync.A_SKIP, true).commit();
        NetJob.schedule(c);
        assertNotNull("booked", job(c));
        NetJob.cancel(c);
        assertNull("and taken away once nothing is owed", job(c));
    }

    /**
     * The ordinary path books it. This is the one that mattered: run() is what MainActivity.onCreate and the reminder
     * take, and it returns on !Net.online before ever reaching check(), so booking inside check() alone left the
     * catch-up unarmed on the path the app actually walks (Gemini on a6e7511, 25 December).
     */
    @Test public void anOfflineOpeningBooksTheCatchUpThroughRun() throws Exception {
        boolean was = Sync.OFF;
        Sync.OFF = false;   // a real build asks; the offline branch returns before any call is made
        try {
            assertNull("nothing is booked before the app is opened", job(c));
            // run() hands the trip to the worker when it is called from the thread that draws, so it is called from
            // one that is not: this is the same code the activity reaches, not a helper beside it
            Thread t = new Thread(() -> Sync.run(c), "opening");
            t.start();
            t.join(20000);
            assertTrue("the opening recorded the debt", Sync.sp(c).getBoolean(Sync.A_SKIP, false));
            assertNotNull("and booked the job that pays it", job(c));
        } finally {
            Sync.OFF = was;   // the switch belongs to the test that flipped it, not to the JVM it runs in
        }
    }

    /**
     * The answer the job hands back to the platform: the debt, still open or paid. This proves the value that goes out
     * of onStartJob; the platform's own retry with backoff cannot be exercised from a unit test, and is not claimed.
     */
    @Test public void theJobHandsBackWhetherACheckIsStillOwed() {
        Sync.sp(c).edit().putBoolean(Sync.A_SKIP, true).commit();
        assertTrue("a debt still open is a retry", NetJob.owed(c));
        Sync.sp(c).edit().putBoolean(Sync.A_SKIP, false).commit();
        assertFalse("a paid debt is not", NetJob.owed(c));
    }

    /** The tests' own switch stops the trip before it books anything. */
    @Test public void theTestSwitchStopsTheTrip() throws Exception {
        boolean was = Sync.OFF;
        Sync.OFF = true;
        try {
            Thread t = new Thread(() -> Sync.run(c), "opening");
            t.start();
            t.join(20000);
            assertNull("no trip, no job", job(c));
            assertFalse("and no debt recorded", Sync.sp(c).getBoolean(Sync.A_SKIP, false));
        } finally {
            Sync.OFF = was;
        }
    }

    /**
     * The job does not cancel itself. It runs catchUp, which used to cancel the very job running it: the system then
     * stopped the job and took its wakelock back before the check had done anything.
     */
    @Test public void theRunningJobDoesNotCancelItself() {
        NetJob.schedule(c);
        assertNotNull("booked", job(c));
        NetJob.RUNNING.set(true);       // what onStartJob sets before it does any work
        try {
            NetJob.cancel(c);
            assertNotNull("a running job is left alone", job(c));
        } finally {
            NetJob.RUNNING.set(false);
        }
        NetJob.cancel(c);
        assertNull("and once it is not running, the debt paid takes it away", job(c));
    }

}
