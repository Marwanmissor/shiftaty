package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The corners, drawn in the directions that used to be square: the calendar's cells are the biggest surface on the
 * screen and they were the sharpest (his voice note, 24 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CornerShotTest {

    private static void draw(int theme, String lang, String name) throws Exception {
        MainActivity a = ThemeShotsTest.open(theme, lang, MainActivity.TAB_CAL);
        UiKit.applyTheme(a, theme);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.tab = MainActivity.TAB_CAL;
        a.render();
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void calendarDarkArabic() throws Exception { draw(MainActivity.THEME_DARK, "ar", "corner-cal-dark-ar"); }

    @Test public void calendarAmoledArabic() throws Exception { draw(MainActivity.THEME_AMOLED, "ar", "corner-cal-amoled-ar"); }

    @Test public void calendarLightEnglish() throws Exception { draw(MainActivity.THEME_LIGHT, "en", "corner-cal-light-en"); }
}
