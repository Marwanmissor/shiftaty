package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * The catch-up runs when the phone gets a network, through a job the platform actually delivers.
 *
 * It hung off a manifest-registered CONNECTIVITY_CHANGE receiver, and the platform's own documentation says that
 * broadcast is delivered only to context-registered receivers and that for apps targeting 24 and higher "declaring a
 * receiver in the manifest doesn't work". The old test called onReceive by hand, so it proved nothing about a phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NetJobScheduleTest {

    @Before public void fresh() { RosterDb.reset(); Sync.OFF = true; }

    @Test public void theCatchUpIsAJobThatWaitsForANetwork() {
        Context c = RuntimeEnvironment.getApplication();
        NetJob.schedule(c);
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        List<JobInfo> all = js.getAllPendingJobs();
        JobInfo mine = null;
        for (JobInfo j : all) if (j.getId() == NetJob.ID) mine = j;
        assertNotNull("the catch-up is booked", mine);
        assertEquals("and it waits for a network rather than a clock",
                JobInfo.NETWORK_TYPE_ANY, mine.getNetworkType());
        assertTrue("and it survives a reboot", mine.isPersisted());
        // periodic, not a one-shot that books itself again: a one-shot with a network present runs, re-books and runs
        // again at once, waking the process over and over with only the catch-up's own gap stopping the network call
        assertTrue("and it is periodic rather than re-arming itself", mine.isPeriodic());
        assertEquals("on the catch-up's own gap", Sync.CATCHUP_GAP_MS, mine.getIntervalMillis());
    }

    @Test public void openingTheAppBooksIt() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        JobScheduler js = (JobScheduler) a.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        boolean found = false;
        for (JobInfo j : js.getAllPendingJobs()) if (j.getId() == NetJob.ID) found = true;
        assertTrue("a plain open arms the catch-up", found);
    }
}
