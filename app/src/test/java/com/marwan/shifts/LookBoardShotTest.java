package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Phase 3 drawn at the size of the phone: the settings board and the Look page, at night and by day, in Liquid Glass.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LookBoardShotTest {

    static void shot(int theme, int page, String name) throws Exception {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        UiKit.applyTheme(a, theme);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.openSettings();
        a.settings.page = page;
        if (a.tabBar != null) a.tabBar.setSelected(a.tab, false);
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void boardAndLook() throws Exception {
        shot(UiKit.THEME_GLASS_NIGHT, SettingsScreen.PAGE_BOARD, "board-night");
        shot(UiKit.THEME_GLASS_NIGHT, SettingsScreen.PAGE_LOOK, "look-night");
        shot(UiKit.THEME_GLASS_DAY, SettingsScreen.PAGE_BOARD, "board-day");
        shot(UiKit.THEME_GLASS_DAY, SettingsScreen.PAGE_LOOK, "look-day");
    }
}
