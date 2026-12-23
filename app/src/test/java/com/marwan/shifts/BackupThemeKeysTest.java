package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * The theme travels in a backup (reviewer item 6).
 *
 * themeFam, themeMode and themeSel were not in the whitelist, so a restore on a new phone dropped the look he chose
 * and left the app on whatever the new phone held.
 */
public class BackupThemeKeysTest {

    @Test public void theThemeKeysAreCarried() {
        assertEquals("the family is a number", 'i', BackupKeys.type("themeFam"));
        assertEquals("so is the mode", 'i', BackupKeys.type("themeMode"));
        assertEquals("the migration marker is a flag", 'b', BackupKeys.type("themeSel"));
    }

    @Test public void aRestoredFamilyIsOneTheAppStillHas() {
        assertEquals(0, BackupKeys.clamp("themeFam", -3));
        assertEquals(UiKit.FAMILIES.length - 1, BackupKeys.clamp("themeFam", 999));
        assertEquals(2, BackupKeys.clamp("themeFam", 2));
    }

    @Test public void aRestoredModeIsOneOfTheThree() {
        assertEquals(Selection.FOLLOW, BackupKeys.clamp("themeMode", -1));
        assertEquals(Selection.NIGHT, BackupKeys.clamp("themeMode", 7));
        assertEquals(Selection.DAY, BackupKeys.clamp("themeMode", Selection.DAY));
    }
}
