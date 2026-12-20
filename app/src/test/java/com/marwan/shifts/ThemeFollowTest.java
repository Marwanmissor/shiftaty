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
        a.pickTheme(dir);
        assertEquals("picking the direction lets it follow the phone again", -1,
                a.sp.getInt("themeSide" + dir, -1));
    }

    /**
     * The combined path Muse caught: the day/night switch writes the side and then draws the look through themeLive.
     * Clearing the side inside themeLive erased the choice the switch had just made, so tapping light on a dark phone
     * did nothing at all.
     */
    @Test public void theDayNightSwitchKeepsTheSideItJustChose() {
        MainActivity a = open();
        // a direction the eight families still keep: a dropped one now lands on the app's own family instead
        int dir = 16;
        a.sp.edit().putInt("theme", dir).remove("themeSide" + dir).commit();
        int light = a.familyTheme(true);          // he tapped light while the phone is dark
        assertEquals("the switch stays on the direction's row", dir, light);
        a.themeLive(light);                        // and the look is drawn the way the switch does it
        assertEquals("the side he chose survives the redraw", 1, a.sp.getInt("themeSide" + dir, -1));
        assertEquals("and the look really is the light side of that direction",
                UiKit.PAIR_DAY[UiKit.pickIndex(dir)], UiKit.concrete(a, dir));
        // and the colours that were actually applied are that side's, not the phone's dark ones
        assertEquals("the drawn background is the light side's",
                UiKit.palette(a, UiKit.PAIR_DAY[UiKit.pickIndex(dir)])[0], UiKit.BG);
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
