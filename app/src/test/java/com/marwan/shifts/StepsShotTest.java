package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The three-step first-run page in both languages and both themes, drawn through the real render path with no
 * hospital and nothing seeded. Pictures only, for him to compare against the direct page.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StepsShotTest {

    @Test public void fourPictures() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            for (int theme : new int[]{MainActivity.THEME_LIGHT, MainActivity.THEME_DARK}) {
                // the activity is opened in the theme under test: the palette is settled when it is created, so a
                // theme flipped afterwards still draws the light one
                MainActivity a = ShotTest.open(lang, theme, false);
                a.sp.edit().clear().putString("hids", "").putString("lang", lang).putInt("theme", theme)
                        .putBoolean("sbg", true).putBoolean("themeIds", true).putString("start_style", "steps").commit();
                a.hidsC = null;
                a.tab = 0;
                UiKit.RTL = !"en".equals(lang);
                EmptyStateShotTest.shot(a, "steps-" + lang + (theme == MainActivity.THEME_LIGHT ? "-light" : "-dark"));
            }
        }
    }
}
