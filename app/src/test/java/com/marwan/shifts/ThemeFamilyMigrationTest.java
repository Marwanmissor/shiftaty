package com.marwan.shifts;

import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A phone that already picked a look keeps it when a new one is put at the head of the family list. The stored value
 * is a row index, so a row added above every other one would silently move every install onto the new look.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemeFamilyMigrationTest {

    static SharedPreferences prefs() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE);
    }

    /** A stored row keeps the look it had: the new family is last, so no row above it moved. */
    @Test public void aStoredRowKeepsItsLook() {
        SharedPreferences sp = prefs();
        sp.edit().clear()
                .putBoolean("themeSel", true).putInt("themeFam", 0).putInt("themeMode", Selection.DAY)
                .commit();
        Selection s = Selection.read(sp);
        assertEquals("the row he picked", 0, s.family);
        assertEquals("and the side he pinned", Selection.DAY, s.mode);
        assertEquals("which draws «هادي», the look he had", UiKit.FAMILIES[0].day, s.id(RuntimeEnvironment.getApplication()));
    }

    /** The merged look is a row of its own at the end, and picking it draws its own night side. */
    @Test public void theMergedLookIsItsOwnRow() {
        SharedPreferences sp = prefs();
        int row = UiKit.FAMILIES.length - 1;
        // the six-family migration has already run on this phone: without its marker, reading the selection would
        // move a saved row onto the six families and this test would be reading the migration, not the row
        sp.edit().clear()
                .putBoolean("themeSel", true).putBoolean("themeFam6", true)
                .putInt("themeFam", row).putInt("themeMode", Selection.NIGHT)
                .commit();
        Selection s = Selection.read(sp);
        assertEquals(row, s.family);
        assertEquals(UiKit.FAMILIES[row].night, s.id(RuntimeEnvironment.getApplication()));
    }

    /** A fresh install still opens on the app's own look: the merged row is additive until he picks it. */
    @Test public void aFreshInstallKeepsTheShippingLook() {
        SharedPreferences sp = prefs();
        sp.edit().clear().commit();
        Selection s = Selection.read(sp);
        assertEquals(0, s.family);
        assertEquals(UiKit.FAMILIES[0].day, s.id(RuntimeEnvironment.getApplication()));
        assertTrue("and the merged look is offered but not default",
                UiKit.isChoice(UiKit.FAMILIES[UiKit.FAMILIES.length - 1].day));
    }
}
