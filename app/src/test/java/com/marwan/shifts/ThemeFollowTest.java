package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Following the phone again. A direction remembers the side he pinned by hand, so picking that direction in the
 * picker has to forget the side: otherwise the look comes back pinned to light or dark and there is no way back
 * to following the phone at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class ThemeFollowTest {

    static MainActivity open() {
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    @Test public void pickingADirectionForgetsTheSideHePinned() {
        MainActivity a = open();
        int dir = 7;                       // a direction with a light and a night side
        a.sp.edit().putInt("themeSide" + dir, 1).apply();
        assertEquals(UiKit.PAIR_DAY[UiKit.pickIndex(dir)], UiKit.concrete(a, dir));
        a.themeLive(dir);
        assertEquals("picking the direction lets it follow the phone again", -1,
                a.sp.getInt("themeSide" + dir, -1));
    }

    @Test public void theDayNightSwitchFromSystemLandsOnAVisibleLook() {
        MainActivity a = open();
        a.themeLive(UiKit.THEME_SYSTEM);
        int t = a.familyTheme(true);
        assertNotEquals("the toggle is not a dead button on the System row", UiKit.THEME_SYSTEM, t);
        assertEquals(UiKit.THEME_LIGHT, t);
        assertNotEquals(UiKit.THEME_SYSTEM, a.familyTheme(false));
    }
}
