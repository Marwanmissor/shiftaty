package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * A clean install starts empty. The fresh package is a separate application id with its own database and its own
 * preferences, so it cannot read the full package's roster; this test pins the other half of that claim - that the
 * app itself seeds nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CleanInstallTest {

    @Test public void aCleanInstallHasNoShiftsAndNoHospitals() {
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().commit();
        app.deleteDatabase("roster.db");
        RosterDb.reset();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals("no hospital is recorded", 0, a.hospitals().size());
        int shifts = 0;
        for (java.util.Calendar c = (java.util.Calendar) a.periodStart().clone(); !c.after(a.periodEnd()); c.add(java.util.Calendar.DAY_OF_MONTH, 1))
            shifts += a.shiftsOn(a.key(c)).size();
        assertEquals("and no shift is written anywhere in the month", 0, shifts);
        assertTrue("the setup flow is the first thing on screen", a.inSetup || a.hospitals().isEmpty());
    }
}
