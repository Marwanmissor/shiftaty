package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The four first-run screens, each rendered full size in both languages and both themes. The steps are reached the
 * way the app reaches them: the running marker and the step number in the preferences, then a render.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SetupShotTest {

    static MainActivity at(int step, String lang, int theme) throws Exception {
        MainActivity a = ShotTest.open(lang, theme, false);
        a.sp.edit().clear()
                .putString("lang", lang).putInt("theme", theme).putBoolean("themeIds", true)
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, step)
                .commit();
        if (step > 0) {
            // the hospital step one makes; the later steps read it
            a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور")
                    .putInt("htu_0", 12).putInt("hc_0", MainActivity.PALETTE[0])
                    .putInt("htl_0", 180).apply();
        }
        a.hidsC = null;
        a.setupPage = null;
        a.tab = 0;
        UiKit.RTL = !"en".equals(lang);
        a.render();
        return a;
    }

    private void four(int step, String name) throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            for (int theme : new int[]{MainActivity.THEME_LIGHT, MainActivity.THEME_DARK}) {
                MainActivity a = at(step, lang, theme);
                ThemeShotsTest.shot(a, name + "-" + lang + "-" + (theme == MainActivity.THEME_LIGHT ? "light" : "dark"));
            }
        }
    }

    @Test public void step1Hospital() throws Exception { four(0, "setup1"); }
    @Test public void step2Roster() throws Exception { four(1, "setup2"); }
    @Test public void step3Alerts() throws Exception { four(2, "setup3"); }
}
