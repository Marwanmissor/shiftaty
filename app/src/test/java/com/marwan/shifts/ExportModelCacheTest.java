package com.marwan.shifts;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The export model is kept only while the pages it describes are the same pages.
 *
 * Its cache key was the roster, the hospitals chosen and the mode - not the month on screen, not the roster's start
 * day, and not the edit counter. So after an edit, or after turning to another month, the sheet, the file and the
 * text all kept describing the pages built before it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExportModelCacheTest {

    @Test public void anEditOrAnotherMonthBuildsThePagesAgain() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        a.hidsC = null;

        Object first = a.exportModel();
        assertSame("nothing changed, so the same pages", first, a.exportModel());

        // an edit bumps the counter every reader of the roster watches
        DataLayer.dataVer++;
        assertNotSame("an edit builds the pages again", first, a.exportModel());

        Object afterEdit = a.exportModel();
        a.periodOffset++;
        assertNotSame("and so does turning to another month", afterEdit, a.exportModel());
    }
}
