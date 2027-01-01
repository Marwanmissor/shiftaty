package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * A backup carries the look, including the two markers that say it has already been moved onto the six. Without them
 * a restore on a new phone runs the migrations again over values already in the new numbering: the black palette
 * falls back to glass and the compact badge turns into the centred pair.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BackupKeepsTheLookTest {

    private SharedPreferences sp;

    @Before public void fresh() {
        sp = Selection.prefs(RuntimeEnvironment.getApplication());
        sp.edit().clear().commit();
    }

    @Test public void theMarkersArePartOfABackup() {
        assertEquals("the family marker is carried", 'b', BackupKeys.type("themeFam6"));
        assertEquals("the arrangement marker is carried", 'b', BackupKeys.type("metSix"));
        assertTrue("and both are allowed through a restore",
                BackupKeys.allowed("themeFam6") && BackupKeys.allowed("metSix"));
    }

    @Test public void aRestoredLookIsTheSameLook() {
        // a backup taken on this version: the black palette, the compact badge, both markers set
        sp.edit().putInt("themeFam", 5).putBoolean("themeFam6", true)
                .putInt(Shape.K_METER, 4).putBoolean("metSix", true).commit();
        assertEquals("the black palette is still the black palette", 5, Selection.read(sp).family);
        // the theme and its shape are one choice, so the theme brings back its own page and its own meter
        assertEquals("and it comes back with its own shape", 5, Shape.read(sp).layout);
        assertEquals("and its own meter", Presets.ALL[5].meter, Shape.read(sp).meter);
    }
}
