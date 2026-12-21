package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The same new-roster sheet in the dark themes, in a class of its own: the skin is resolved once per process, so a
 * second theme in the same run would render with the first one's colours and prove nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterNewDarkShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void arabicDark() throws Exception { RosterNewShotTest.run("ar", MainActivity.THEME_DARK); }
    @Test public void englishDark() throws Exception { RosterNewShotTest.run("en", MainActivity.THEME_DARK); }
}
