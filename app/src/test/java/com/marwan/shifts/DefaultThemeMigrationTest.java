package com.marwan.shifts;

import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The app's old own look is gone from the list, and nothing is left pointing at it.
 *
 * One guard, not a migration: a stored theme id that no longer exists falls back to the new default instead of
 * drawing nothing. His own phone runs a beta build, so his install is exactly the case that hits it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class DefaultThemeMigrationTest {

    static MainActivity openLegacy(int theme) {
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putBoolean("sbg", true).putBoolean("themeIds", true).putInt("theme", theme)
                .putString("hids", "0").putString("h0", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0623").putInt("htu_0", 12)
                .commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    static MainActivity openFamily(int fam, int mode) {
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putBoolean("themeSel", true).putBoolean("themeFam6", true)
                .putInt("themeFam", fam).putInt("themeMode", mode)
                .putBoolean("sbg", true).putBoolean("themeIds", true)
                .putString("hids", "0").putString("h0", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0623").putInt("htu_0", 12)
                .commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    @Test public void aStoredIdThatNoLongerExistsDrawsTheDefault() {
        for (int legacy : new int[]{0, 1, 99}) {
            openLegacy(legacy);
            // the default is the app's own family, which is Liquid Glass since the six families: the merged look was
            // its own row before that and is not the default any more
            org.junit.Assert.assertTrue("a stored id " + legacy + " draws the default, not nothing: " + UiKit.CUR,
                    UiKit.CUR == UiKit.FAMILIES[0].day || UiKit.CUR == UiKit.FAMILIES[0].night);
        }
    }

    @Test public void aStoredFamilyPastTheEndDrawsTheDefault() {
        openFamily(99, Selection.NIGHT);
        org.junit.Assert.assertTrue("a family 99 draws the default: " + UiKit.CUR,
                UiKit.CUR == UiKit.FAMILIES[0].day || UiKit.CUR == UiKit.FAMILIES[0].night);
    }

    @Test public void everyOtherFamilyKeepsItsOwnLook() {
        for (int i = 1; i < UiKit.FAMILIES.length; i++) {
            openFamily(i, Selection.DAY);
            org.junit.Assert.assertEquals("family " + i + " is still its own day side",
                    UiKit.FAMILIES[i].day, UiKit.CUR);
        }
    }

    @Test public void theRemovedLookIsNowhereInTheList() {
        for (UiKit.Family f : UiKit.FAMILIES)
            org.junit.Assert.assertTrue("no family offers the removed look",
                    f.day != 1 && f.day != 0 && f.night != 1 && f.night != 0);
        for (UiKit.PickRow r : UiKit.PICKS)
            org.junit.Assert.assertTrue("no picker row offers the removed look",
                    r.id != 1 && r.id != 0 && r.day != 1 && r.day != 0 && r.night != 1 && r.night != 0);
    }
}
