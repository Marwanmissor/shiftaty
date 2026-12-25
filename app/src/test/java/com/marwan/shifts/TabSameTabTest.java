package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The tab he is already on is the way out of the settings board. Tapping it used to return at the top of goTab and
 * leave the board open, which reads as a dead tab (his videos of build 83).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TabSameTabTest {

    @Test public void tappingTheSameTabClosesTheSettingsBoard() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى").putInt("htu_0", 12).commit();
        a.tab = MainActivity.TAB_TOOLS;
        a.settingsOpen = true;
        a.render();
        assertTrue("the board is open", a.settingsOpen);

        a.goTab(MainActivity.TAB_TOOLS);
        assertEquals("tapping the tab he is on closes it", false, a.settingsOpen);
        assertEquals("and the tab is unchanged", MainActivity.TAB_TOOLS, a.tab);
    }

    @Test public void tappingTheSameTabWithNothingOpenDoesNothing() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.tab = MainActivity.TAB_TODAY;
        a.settingsOpen = false;
        a.render();
        a.goTab(MainActivity.TAB_TODAY);
        assertEquals("still on the same tab", MainActivity.TAB_TODAY, a.tab);
        assertEquals("and nothing opened", false, a.settingsOpen);
    }
}
