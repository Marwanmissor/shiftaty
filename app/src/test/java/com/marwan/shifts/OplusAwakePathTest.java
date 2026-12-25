package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The OnePlus path to the screen that keeps the app alive.
 *
 * ColorOS 12 and Realme UI 3 moved the startup list to com.oplus.safe, and OxygenOS 15 and ColorOS 15 keep the
 * startup and battery policy in com.oplus.battery. Neither was in the awaker's list nor in the manifest's queries, so
 * on his phone the app could not even see those screens and fell back to the system list, which is the one that phone
 * does not honour.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class OplusAwakePathTest {

    private Context c;

    @Before public void fresh() {
        RosterDb.reset();
        c = RuntimeEnvironment.getApplication();
    }

    static boolean has(String[][] table, String pkg, String cls) {
        for (String[] t : table) if (t[0].equals(pkg) && t[1].equals(cls)) return true;
        return false;
    }

    @Test public void theOnePlusTableKnowsBothNamespaces() {
        String[][] t = Awake.autostartTable("oneplus");
        assertNotNull("OnePlus has a table", t);
        assertTrue("the startup list that moved to com.oplus.safe",
                has(t, "com.oplus.safe", "com.oplus.safe.permission.startup.StartupAppListActivity"));
        assertTrue("the battery policy app of OxygenOS 15",
                has(t, "com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"));
        assertTrue("and the older names are still there for the older phones",
                has(t, "com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"));
        assertTrue("including OnePlus's own", has(t, "com.oneplus.security",
                "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"));
        assertEquals("and the newest name is tried first", "com.oplus.safe", t[0][0]);
    }

    /** What he actually gets: the first screen the phone answers with, and the new name wins when it exists. */
    @Test public void theScreenThePhoneAnswersWithIsTheOneOpened() {
        android.content.pm.PackageManager pm = c.getPackageManager();
        ComponentName modern = new ComponentName("com.oplus.safe",
                "com.oplus.safe.permission.startup.StartupAppListActivity");
        Intent in = new Intent().setComponent(modern);
        ResolveInfo ri = new ResolveInfo();
        ri.activityInfo = new android.content.pm.ActivityInfo();
        ri.activityInfo.packageName = modern.getPackageName();
        ri.activityInfo.name = modern.getClassName();
        Shadows.shadowOf(pm).addResolveInfoForIntent(in, ri);

        String[][] table = Awake.autostartTable("oplus oneplus");
        Intent got = null;
        for (String[] t : table) {
            Intent i = new Intent().setComponent(new ComponentName(t[0], t[1]));
            if (pm.resolveActivity(i, 0) != null) { got = i; break; }
        }
        assertNotNull("a screen was found", got);
        assertEquals("and it is the modern startup list", modern, got.getComponent());
    }
}
