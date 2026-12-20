package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Today in both languages and both themes, rendered from the same harness for every step of moving the screens onto
 * the resolved skin. The pictures are the check: the migration is only correct if not one pixel moves.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodaySkinTest {

    @Test public void fourShots() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            for (int theme : new int[]{MainActivity.THEME_LIGHT, MainActivity.THEME_DARK}) {
                MainActivity a = ShotTest.open(lang, theme, true);
                // a roster, so the screen has something to say rather than an empty day
                java.util.Calendar d = (java.util.Calendar) a.periodStart().clone();
                for (int k = 0; k < 5; k++) {
                    a.db().putRaw("d_" + a.key(d),
                            ShiftStore.encode(java.util.Arrays.asList(new int[][]{{k % 3, k % 2, 0, 0}})));
                    d.add(java.util.Calendar.DAY_OF_MONTH, 1);
                }
                UiKit.RTL = !"en".equals(lang);
                a.render();
                ThemeShotsTest.shot(a, "tskin-" + lang + "-" + (theme == MainActivity.THEME_LIGHT ? "light" : "dark"));
            }
        }
    }
}
