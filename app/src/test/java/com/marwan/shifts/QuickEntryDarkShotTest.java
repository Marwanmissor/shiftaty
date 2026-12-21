package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The same sheet in the dark themes, in its own class: the skin is resolved once per process. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuickEntryDarkShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void arabicDark() throws Exception { QuickEntryShotTest.run("ar", UiKit.THEME_DARK); }
    @Test public void englishDark() throws Exception { QuickEntryShotTest.run("en", UiKit.THEME_DARK); }
}
