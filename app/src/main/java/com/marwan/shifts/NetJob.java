package com.marwan.shifts;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

/**
 * The network coming back is the trigger for a check that could not run without it.
 *
 * This was a manifest-registered CONNECTIVITY_CHANGE receiver, which has not worked since apps started targeting
 * Android 7.0: the platform's own documentation says the broadcast "is delivered only to context-registered receivers"
 * and that for apps targeting 24 and higher "declaring a receiver in the manifest doesn't work". So the catch-up never
 * ran on a modern phone, and the test that covered it passed only because it called onReceive by hand.
 *
 * A JobScheduler job constrained to a network is the supported way to say the same thing: it runs when the phone has a
 * connection, and it books itself again on the way out so it stays armed for the next time one comes back.
 */
public class NetJob extends JobService {

    static final int ID = 4207;

    /** The period is the catch-up's own gap: the job cannot ask for anything more often than the check would run. */
    static final long PERIOD_MS = Sync.CATCHUP_GAP_MS;

    /**
     * Books the check to run when the phone has a network, once every catch-up gap.
     *
     * It is periodic, and that is the point: the first version was a one-shot that booked itself again in its own
     * finally block, and with a network present a freshly booked job's constraints are met at once - the job would run
     * again immediately, over and over, with only the catch-up's internal gap stopping the network call while the
     * process was woken each time. A periodic job is the platform's own answer to "about this often": it is batched
     * with other work, it is deferred in Doze, and it does not need to re-arm itself.
     *
     * Safe to call on every open: an existing job is left alone rather than replaced, so opening the app does not keep
     * pushing the next run into the future.
     */
    static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            for (JobInfo j : js.getAllPendingJobs()) if (j.getId() == ID) return;
            JobInfo job = new JobInfo.Builder(ID, new ComponentName(c, NetJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(PERIOD_MS)
                    .setPersisted(true)
                    .build();
            js.schedule(job);
        } catch (Throwable ignored) {
        }
    }

    @Override public boolean onStartJob(final JobParameters p) {
        new Thread(() -> {
            try {
                SharedPreferences sp = Sync.sp(getApplicationContext());
                Sync.catchUp(getApplicationContext(), sp);
            } catch (Throwable ignored) {
            } finally {
                jobFinished(p, false);
            }
        }, "net-job").start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters p) {
        return true;    // the system took the phone away: ask for the job again
    }
}
