package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The export sheet in the dark themes, in its own class: the skin is resolved once per process. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportScreenDarkShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void arabicDark() throws Exception { ExportScreenShotTest.run("ar", UiKit.THEME_DARK); }
    @Test public void englishDark() throws Exception { ExportScreenShotTest.run("en", UiKit.THEME_DARK); }
}
