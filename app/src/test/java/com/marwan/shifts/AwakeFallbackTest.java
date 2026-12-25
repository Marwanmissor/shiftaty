package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * When the maker's screen is not there, the second step lands on Android's own battery list - never on nothing.
 *
 * Two rows in the awaker's table are unconfirmed, and a vendor screen that has moved on resolves to nothing. That is
 * allowed to cost a no-op, and it is not allowed to cost the row: the phone has to end up on a screen it can use.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AwakeFallbackTest {

    private Context c;

    @Before public void fresh() { c = RuntimeEnvironment.getApplication(); }

    /** No maker screen answers: the system's own battery list is what he gets. */
    @Test public void withoutAMakerScreenTheSystemListIsUsed() {
        PackageManager pm = c.getPackageManager();
        Intent list = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
        ResolveInfo ri = new ResolveInfo();
        ri.activityInfo = new ActivityInfo();
        ri.activityInfo.packageName = "com.android.settings";
        ri.activityInfo.name = "com.android.settings.Settings$HighPowerApplicationsActivity";
        Shadows.shadowOf(pm).addResolveInfoForIntent(list, ri);

        Intent got = Awake.secondStep(c);
        assertNotNull("a second step is offered", got);
        assertEquals("and it is the system battery list", Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                got.getAction());
    }

    /** Nothing at all answers: the row is not offered rather than opening a screen that does not exist. */
    @Test public void withNothingToOpenTheStepIsNotOffered() {
        assertNull("no maker screen and no system list", Awake.secondStep(c));
    }
}
