package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.assertFalse;

/** The tools grid after «أدوات زيادة» came out, in both languages, and a check that nothing points at it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ToolsShotTest {

    @Test public void theToolsGrid() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            MainActivity a = ShotTest.open(loc, UiKit.THEME_LIGHT, true);
            ShotTest.seed(a);
            a.tab = 3;
            a.render();
            ShotTest.shot(a, "tools-" + (loc.startsWith("ar") ? "ar" : "en"));
            StringBuilder all = new StringBuilder();
            StatsShotTest.collect(a.getWindow().getDecorView(), all);
            assertFalse("«أدوات زيادة» is gone from the grid", all.toString().contains("أدوات زيادة"));
        }
    }
}
