package com.marwan.shifts;

import android.app.AlertDialog;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The add-hospital sheet as it opens from the hospital card: its name, its colour, the 12 / 18 / 24 unit and the
 * monthly target, in both languages. Renders only - the rules it has to obey are in HospitalSheetRulesTest.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HospitalSheetShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    static void run(String lang, int theme) throws Exception {
        MainActivity a = ShotTest.open(lang, theme, false);
        a.sp.edit().putString("hids", "0,1").putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 18).putInt("hc_0", MainActivity.PALETTE[0]).commit();
        a.hidsC = null;
        a.render();
        if (a.settings == null) a.settings = new SettingsScreen(a);
        AlertDialog d = a.settings.editHospital(0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        ExportScreenShotTest.shot(d, "hospital-sheet-" + lang + (theme == UiKit.THEME_DARK ? "-dark" : "-light"));
    }

    @Test public void arabicLight() throws Exception { run("ar", UiKit.THEME_LIGHT); }
    @Test public void englishLight() throws Exception { run("en", UiKit.THEME_LIGHT); }
    @Test public void arabicDark() throws Exception { run("ar", UiKit.THEME_DARK); }
}
