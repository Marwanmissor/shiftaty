package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A restore that fails half way through. The roster went in first and the settings after it, so a failure between
 * the two left the phone with the new roster and the old settings and no way back. applyBackup now remembers both
 * before it touches either, and restorePrefs is the half that puts the settings back exactly as they were.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class BackupRollbackTest {

    static MainActivity open() {
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    @Test public void theSettingsComeBackExactlyAsTheyWere() {
        MainActivity a = open();
        SharedPreferences sp = a.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().commit();
        sp.edit().putInt("travelgap", 15).putBoolean("remind", true).putString("lang", "ar").commit();
        Map<String, ?> before = new HashMap<>(sp.getAll());
        // the restore overwrites them, and then fails
        sp.edit().putInt("travelgap", 3).putBoolean("remind", false).putString("lang", "en").putInt("junk", 1).commit();
        a.restorePrefs(before);
        assertEquals(15, sp.getInt("travelgap", 0));
        assertTrue(sp.getBoolean("remind", false));
        assertEquals("ar", sp.getString("lang", ""));
        assertFalse("a key the restore added is gone again", sp.contains("junk"));
    }
}
