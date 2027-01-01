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

    /**
     * True while this service is running a job. A job must never cancel itself: the cancel asks the system to stop the
     * job that is running, onStopJob fires, and the network and the JobScheduler wakelock go back before the work the
     * job was booked for has run. Only jobFinished ends it.
     */
    static final java.util.concurrent.atomic.AtomicBoolean RUNNING =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /** How long the phone may wait before the owed check runs: the same gap the catch-up itself keeps. */
    static final long PERIOD_MS = Sync.CATCHUP_GAP_MS;

    /**
     * Books the owed check, once, for when the phone has had a network for a while.
     *
     * It is booked only when there is a debt - a check that could not run for lack of a connection - and it is a
     * one-shot with a minimum latency rather than a periodic job: a periodic job would wake the process every quarter
     * of an hour for the life of the install to find nothing to do, on a phone he carries through a twenty-four hour
     * shift. No debt, no job, nothing waking up (Gemini on b4f665b, 25 December).
     *
     * The latency is what keeps it from looping: a job booked the moment one finishes, with its network constraint
     * already satisfied, would run again at once.
     */
    static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            for (JobInfo j : js.getAllPendingJobs()) if (j.getId() == ID) return;   // already owed and booked
            JobInfo job = new JobInfo.Builder(ID, new ComponentName(c, NetJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setMinimumLatency(PERIOD_MS)
                    // the platform's own retry starts at thirty seconds and doubles: four of those are spent before
                    // the fifteen-minute gap this job exists for has passed. Ask for the gap as the backoff instead.
                    .setBackoffCriteria(PERIOD_MS, JobInfo.BACKOFF_POLICY_EXPONENTIAL)  // millis first: the TimeUnit form is API 24
                    .setPersisted(true)
                    .build();
            js.schedule(job);
        } catch (Throwable ignored) {
        }
    }

    /** Whether a check is still owed: the answer this job hands back to the platform when it finishes. */
    static boolean owed(Context c) {
        try { return Sync.sp(c).getBoolean(Sync.A_SKIP, false); } catch (Throwable t) { return false; }
    }

    /** The debt is paid: nothing is left to wake up for. Does nothing while this service is running its own job. */
    static void cancel(Context c) {
        if (RUNNING.get()) return;
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js != null) js.cancel(ID);
        } catch (Throwable ignored) {
        }
    }

    @Override public boolean onStartJob(final JobParameters p) {
        CrashLog.install(this);
        RUNNING.set(true);
        new Thread(() -> {
            boolean owed = true;
            try {
                SharedPreferences sp = Sync.sp(getApplicationContext());
                Sync.catchUp(getApplicationContext(), sp);
                // This job is what runs when the network comes back, so it also fetches the prayer months the phone
                // is missing: a month that was missed while the phone was offline is the reason a day's alerts had no
                // times at all, and the update check alone never filled it.
                Sync.fetch(getApplicationContext(), sp, Sync.thisMonth());
                Sync.fetch(getApplicationContext(), sp, Sync.nextMonth());
                // the call failed again: the debt is still written, so the job asks for a retry instead of dying with
                // the one case it exists for still open
                owed = owed(getApplicationContext());
            } catch (Throwable ignored) {
            } finally {
                RUNNING.set(false);
                jobFinished(p, owed);
            }
        }, "net-job").start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters p) {
        return true;    // the system took the phone away: ask for the job again
    }
}
