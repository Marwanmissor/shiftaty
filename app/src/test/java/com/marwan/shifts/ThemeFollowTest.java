package com.marwan.shifts;

import android.content.res.Configuration;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * A look is a family and a mode: follow the phone, or that family's day side, or its night side.
 *
 * The phone flipping is what the whole thing turns on. Following it must flip the look while the app is open, and
 * following it must stay inside the family he picked rather than dropping to the app's own look. A side he chose by
 * hand is his, and the phone flipping afterwards must not touch it - the two used to be mixed, so a stored day id rode
 * the phone while a stored night id was pinned.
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

    /** The phone going to night, or back to day, without recreating anything: what the app sees on a config change. */
    static void phoneNight(MainActivity a, boolean night) {
        Configuration c = a.getResources().getConfiguration();
        c.uiMode = night ? (c.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES
                : (c.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
    }

    /**
     * The rule this replaces was "a fresh install opens on the app's own family, Liquid Glass". The sealed release plan
     * names the default look as AMOLED (#5, index 4); the side is still the phone's to decide, and AMOLED draws the
     * same palette on both sides.
     */
    @Test public void aFreshInstallFollowsThePhone() {
        MainActivity a = open();
        a.sp.edit().clear().commit();
        Selection s = Selection.of(a);
        assertEquals("the plan's default family: AMOLED", Selection.AMOLED_FAMILY, s.family);
        assertEquals("and the phone decides the side", Selection.FOLLOW, s.mode);
        phoneNight(a, true);
        assertEquals("night on the phone draws the night side",
                UiKit.FAMILIES[Selection.AMOLED_FAMILY].night, Selection.of(a).id(a));
        phoneNight(a, false);
        assertEquals("and day draws the day side",
                UiKit.FAMILIES[Selection.AMOLED_FAMILY].day, Selection.of(a).id(a));
    }

    /** Following the phone keeps the family: a man on Ink gets Ink after dark, not the app's own look. */
    @Test public void followingThePhoneKeepsTheFamilyHeChose() {
        MainActivity a = open();
        // a row tap takes the family and leaves the side: on a following phone it stays following, on Ink
        a.pickLook(Selection.familyOf(UiKit.THEME_INK));
        Selection s = Selection.of(a);
        assertEquals("he picked Ink", Selection.familyOf(UiKit.THEME_INK), s.family);
        assertEquals("and the row did not pin a side of its own", Selection.FOLLOW, s.mode);
        // now he asks to follow the phone from inside Ink
        a.themeLive(UiKit.FOLLOW_SYSTEM);
        assertEquals("still Ink", Selection.familyOf(UiKit.THEME_INK), Selection.of(a).family);
        assertEquals("and following", Selection.FOLLOW, Selection.of(a).mode);
        phoneNight(a, true);
        assertEquals("Ink after dark, not Matte", UiKit.FAMILIES[Selection.familyOf(UiKit.THEME_INK)].night,
                Selection.of(a).id(a));
        phoneNight(a, false);
        assertEquals("Ink by day", UiKit.THEME_INK, Selection.of(a).id(a));
    }

    /** A side he chose by hand is his: the phone flipping afterwards must not move it. */
    @Test public void aChosenSideSurvivesThePhoneFlipping() {
        MainActivity a = open();
        a.familyTheme(true);                   // the switch pins the day side
        a.pickLook(Selection.familyOf(UiKit.THEME_INK));          // and the row takes the family, not the side
        phoneNight(a, true);
        assertEquals("a chosen day side does not follow the phone into the dark", UiKit.THEME_INK,
                Selection.of(a).id(a));
        assertEquals("and the selection still says day", Selection.DAY, Selection.of(a).mode);
        a.familyTheme(false);                  // the switch pins the night side
        a.pickLook(Selection.familyOf(UiKit.THEME_INK_NIGHT));    // the same family again, from its night row
        phoneNight(a, false);
        assertEquals("a chosen night side does not follow the phone into the light", UiKit.THEME_INK_NIGHT,
                Selection.of(a).id(a));
        assertEquals("and the selection still says night", Selection.NIGHT, Selection.of(a).mode);
    }

    /** The day/night switch moves the side of the family he is on, and never leaves it. */
    @Test public void theDayNightSwitchStaysInTheFamily() {
        MainActivity a = open();
        a.pickLook(Selection.familyOf(UiKit.THEME_EMERALD));
        int light = a.familyTheme(true), dark = a.familyTheme(false);
        assertEquals("the light side of the same family", UiKit.THEME_EMERALD, light);
        assertEquals("and its night side", UiKit.THEME_EMERALD_NIGHT, dark);
        assertEquals("both in one family", Selection.familyOf(light), Selection.familyOf(dark));
    }

    /** The switch from a following look still lands on a side he can see, in the family he is on. */
    @Test public void theDayNightSwitchFromFollowingLandsOnTheFamily() {
        MainActivity a = open();
        // a look the six families still hold: Timetable was dropped into the app's own family, so asking it for its
        // own light side would be asking a look the picker no longer offers
        a.pickLook(Selection.familyOf(UiKit.THEME_INK));
        a.themeLive(UiKit.FOLLOW_SYSTEM);
        int light = a.familyTheme(true);
        assertEquals("a visible side, not the follow-system id", UiKit.THEME_INK, light);
        assertEquals("and it pins the side he asked for", Selection.DAY, Selection.of(a).mode);
    }

    /** The theme id is what gets drawn, and the picker marks the row the selection names. */
    @Test public void thePickerMarksTheSelection() {
        MainActivity a = open();
        a.familyTheme(false);                  // the night side, pinned by the switch
        a.pickLook(Selection.familyOf(UiKit.THEME_SANDSTONE_NIGHT));
        Selection s = Selection.of(a);
        assertEquals(Selection.familyOf(UiKit.THEME_SANDSTONE), s.family);
        assertEquals(Selection.NIGHT, s.mode);
        a.themeLive(UiKit.FOLLOW_SYSTEM);
        assertEquals("following is its own row, not a family", Selection.FOLLOW, Selection.of(a).mode);
    }
}
