package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A backup taken with a theme other than the default restores that theme (reviewer item 6).
 *
 * themeFam, themeMode and themeSel were not in the restore whitelist, so the reader skipped them and the restored
 * phone came up on whatever look it already had - the family, the day/night mode and the marker that says the theme
 * keys have been read once all went missing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemeRestoreTest {

    @Before public void fresh() { RosterDb.reset(); }

    private static JSONObject doc(int family, int mode, boolean migrated) throws Exception {
        JSONObject d = new JSONObject();
        d.put("v", 2);
        d.put("themeFam", new JSONObject().put("t", "i").put("v", family));
        d.put("themeMode", new JSONObject().put("t", "i").put("v", mode));
        d.put("themeSel", new JSONObject().put("t", "b").put("v", migrated));
        return d;
    }

    @Test public void aRestoreBringsBackTheFamilyAndTheMode() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        int family = UiKit.FAMILIES.length - 1;
        a.applyBackup(doc(family, Selection.NIGHT, true));
        Selection sel = Selection.of(a);
        assertEquals("the family he picked comes back", family, sel.family);
        assertEquals("and the side it was on", Selection.NIGHT, sel.mode);
        assertTrue("and the marker that says the theme was already read", a.sp.getBoolean("themeSel", false));
    }

    @Test public void aFamilyTheAppNoLongerHasIsClampedNotWrittenBlind() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.applyBackup(doc(999, 9, true));
        Selection sel = Selection.of(a);
        assertEquals("the family stays inside the list the app has", UiKit.FAMILIES.length - 1, sel.family);
        assertEquals("and the mode inside its three", Selection.NIGHT, sel.mode);
    }
}
