package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowJobService;

/**
 * The job tells the platform it is finished, and whether it wants the retry.
 *
 * NetJob.owed() was tested on its own, so the one line that carries its answer out - jobFinished(params, owed) - had
 * no test at all: a job that never finished would hold the phone's wakelock and never be run again (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NetJobFinishTest {

    static ShadowJobService run(Context c, boolean debt) throws Exception {
        Sync.sp(c).edit().putBoolean(Sync.A_SKIP, debt).commit();
        NetJob job = Robolectric.buildService(NetJob.class).create().get();
        ShadowJobService shadow = Shadows.shadowOf(job);
        job.onStartJob(null);   // the work runs on its own thread and finishes there
        for (int i = 0; i < 200 && !shadow.getIsJobFinished(); i++) Thread.sleep(25);
        assertTrue("the job says it is finished", shadow.getIsJobFinished());
        return shadow;
    }

    @Test public void anOpenDebtAsksForTheRetry() throws Exception {
        ShadowJobService s = run(RuntimeEnvironment.getApplication(), true);
        assertTrue("a check still owed is a retry", s.getIsRescheduleNeeded());
    }

    @Test public void aPaidDebtDoesNot() throws Exception {
        ShadowJobService s = run(RuntimeEnvironment.getApplication(), false);
        assertFalse("nothing owed, nothing to retry", s.getIsRescheduleNeeded());
    }
}
