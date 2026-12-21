package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The same confirm box in the dark themes, in its own class: the skin is resolved once per process. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ConfirmDarkShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void arabicDark() throws Exception { ConfirmShotTest.run("ar", UiKit.THEME_DARK); }
    @Test public void englishDark() throws Exception { ConfirmShotTest.run("en", UiKit.THEME_DARK); }
}
