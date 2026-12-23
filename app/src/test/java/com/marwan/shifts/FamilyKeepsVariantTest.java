package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/**
 * The family and the day/night variant are two decisions, and the picker draws a row per side. What a tap does is
 * take the family from the row and leave the side he is on, so a day row touched on a night phone keeps the night and
 * the switch at the top stays the only thing that turns night into day. Tapping a row used to set the side from the
 * row itself, which dropped him back to day - his report from the phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class FamilyKeepsVariantTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putBoolean("themeSel", true)
                .putInt("themeFam", 0).putInt("themeMode", Selection.NIGHT).commit();
        return a;
    }

    @Test public void aDayRowOnANightPhoneKeepsTheNight() {
        MainActivity a = open();
        assertEquals("on night to begin with", Selection.NIGHT, Selection.of(a).mode);
        a.pickTheme(UiKit.FAMILIES[3].day);
        assertEquals("the family came from the row", 3, Selection.of(a).family);
        assertEquals("and the night stayed", Selection.NIGHT, Selection.of(a).mode);
        assertEquals("the look is the new family's night", UiKit.FAMILIES[3].night, Selection.of(a).id(a));
    }

    @Test public void aNightRowOnADayPhoneKeepsTheDay() {
        MainActivity a = open();
        a.sp.edit().putInt("themeMode", Selection.DAY).commit();
        a.pickTheme(UiKit.FAMILIES[5].night);
        assertEquals(5, Selection.of(a).family);
        assertEquals("the day stayed", Selection.DAY, Selection.of(a).mode);
        assertEquals(UiKit.FAMILIES[5].day, Selection.of(a).id(a));
    }

    @Test public void followingThePhoneKeepsFollowingIt() {
        MainActivity a = open();
        a.sp.edit().putInt("themeMode", Selection.FOLLOW).commit();
        a.pickTheme(UiKit.FAMILIES[2].day);
        assertEquals(2, Selection.of(a).family);
        assertEquals("still following the phone, on the new family", Selection.FOLLOW, Selection.of(a).mode);
    }

    @Test public void theFollowRowStopsTheSideAndKeepsTheFamily() {
        MainActivity a = open();
        a.pickTheme(UiKit.FOLLOW_SYSTEM);
        assertEquals("the family he had stays", 0, Selection.of(a).family);
        assertEquals(Selection.FOLLOW, Selection.of(a).mode);
    }

    @Test public void theSwitchIsTheOnlyControlThatChangesTheSide() {
        MainActivity a = open();
        assertEquals(Selection.NIGHT, Selection.of(a).mode);
        a.switchTheme(true);
        assertEquals("the switch turned it to day", Selection.DAY, Selection.of(a).mode);
        assertEquals("and the family stayed", 0, Selection.of(a).family);
        assertEquals(UiKit.FAMILIES[0].day, Selection.of(a).id(a));
    }

    @Test public void thePickerDrawsARowPerSide() {
        MainActivity a = open();
        android.widget.LinearLayout root = new android.widget.LinearLayout(a);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        a.settings = new SettingsScreen(a);
        a.settings.lookPage(root);
        android.widget.LinearLayout card = (android.widget.LinearLayout) root.getChildAt(0);
        // the day/night switch, then following the phone, then sixteen rows: eight families, a day and a night each
        assertEquals("sixteen rows and the phone's own answer", 2 + UiKit.CHOICES.length, card.getChildCount());
        assertEquals("and that is eight families twice over", 16, UiKit.CHOICES.length);
    }

    @Test public void noTwoRowsCarryTheSameName() {
        MainActivity a = open();
        java.util.Set<String> names = new java.util.HashSet<>();
        for (int t : UiKit.CHOICES)
            assertEquals("two rows read the same: " + UiKit.THEME_NAME[t], true, names.add(UiKit.THEME_NAME[t]));
    }
}
