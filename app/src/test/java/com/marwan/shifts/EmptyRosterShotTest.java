package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The new roster's hospital page, drawn in both languages and both lights so it can be looked at without a phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EmptyRosterShotTest {

    private static void draw(String lang, int theme, String name) throws Exception {
        // the theme is applied before the activity is made, the way ThemeShotsTest does it: applying it afterwards
        // leaves the window on the previous background, and a dark frame came out light with its title invisible
        MainActivity a = ThemeShotsTest.open(theme, lang, 0);
        // the theme is applied here and not only through the prefs: the harness follows the phone's own light mode,
        // so a dark frame came out light. The window takes the skin's background with it, or the page sits on the
        // previous one and its ink disappears into it
        UiKit.applyTheme(a, theme);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.startEmptyRoster();
        a.render();
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void arabicLight() throws Exception { draw("ar", MainActivity.THEME_LIGHT, "empty-roster-ar-light"); }

    @Test public void arabicDark() throws Exception { draw("ar", MainActivity.THEME_DARK, "empty-roster-ar-dark"); }

    @Test public void englishLight() throws Exception { draw("en", MainActivity.THEME_LIGHT, "empty-roster-en-light"); }

    @Test public void englishDark() throws Exception { draw("en", MainActivity.THEME_DARK, "empty-roster-en-dark"); }
}
