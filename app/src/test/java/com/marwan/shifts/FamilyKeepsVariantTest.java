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

    /**
     * The rule this replaces was "the picker draws one card per family", six. The sealed release plan makes twenty
     * looks and the picker draws one card per look, so the count follows the table.
     */
    @Test public void thePickerDrawsOneCardPerLook() {
        MainActivity a = open();
        android.widget.LinearLayout root = new android.widget.LinearLayout(a);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        a.settings = new SettingsScreen(a);
        a.settings.lookPage(root);
        // the page is one list since his decision of 26 December: the side first, then the looks, then the
        // palettes on their own under advanced colours. The family grid still draws one card per family, inside that
        // last section, so a palette is reachable without being one of the twenty looks.
        android.widget.LinearLayout side = (android.widget.LinearLayout) root.getChildAt(0);
        assertEquals("the side is one control, not a row per side", 3,
                ((android.widget.LinearLayout) side.getChildAt(0)).getChildCount());
        android.widget.LinearLayout looks = (android.widget.LinearLayout) root.getChildAt(1);
        android.widget.LinearLayout lookList = (android.widget.LinearLayout) looks.getChildAt(1);
        assertEquals("the twenty looks are one list", Presets.ALL.length, lookList.getChildCount());
        android.widget.LinearLayout advanced = (android.widget.LinearLayout) root.getChildAt(2);
        android.widget.LinearLayout grid = (android.widget.LinearLayout) advanced.getChildAt(1);
        assertEquals("two to a row", 3, grid.getChildCount());
        int cards = 0;
        for (int i = 0; i < grid.getChildCount(); i++)
            cards += ((android.widget.LinearLayout) grid.getChildAt(i)).getChildCount();
        assertEquals("one card per family and no more", UiKit.FAMILIES.length, cards);
        assertEquals("six families", 6, UiKit.FAMILIES.length);
    }

    /**
     * Six cards, six names. The check used to run over the sixteen side ids, and AMOLED now carries one id on both
     * sides - a surface that is one colour by nature - so the same name twice there is the same look twice, not two
     * looks that read alike. What he picks from is the family, so that is what has to be distinguishable.
     */
    @Test public void noTwoFamiliesCarryTheSameName() {
        MainActivity a = open();
        java.util.Set<String> names = new java.util.HashSet<>();
        for (UiKit.Family f : UiKit.FAMILIES)
            assertEquals("two families read the same: " + UiKit.THEME_NAME[f.day], true, names.add(UiKit.THEME_NAME[f.day]));
        assertEquals("six cards, six names", UiKit.FAMILIES.length, names.size());
    }
}
