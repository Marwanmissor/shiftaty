package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The day screen as the build draws it, both languages, with a month that looks like his: the frame that goes with a
 * build so he can see the app he is about to install before he installs it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MainScreenFrameTest {

    private void shot(String lang, String name) throws Exception {
        MainActivity a = ShotTest.open(lang, 1, true);
        ShotTest.seed(a);
        a.tab = 0;
        ShotTest.shot(a, name);
    }

    @Test public void arabic() throws Exception { shot("ar", "main-ar"); }

    @Test public void english() throws Exception { shot("en", "main-en"); }
}
