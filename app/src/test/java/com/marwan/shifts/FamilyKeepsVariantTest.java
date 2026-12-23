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
 * The family and the day/night variant are two decisions. Choosing a family keeps the side he is on: on night, a new
 * family arrives on its night; on day, on its day; following the phone, still following it. Tapping a family used to
 * set the side from the row that was tapped, so a family change dropped him back to day - his report from the phone.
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

    @Test public void nightStaysNightAcrossAFamilyChange() {
        MainActivity a = open();
        assertEquals("on night to begin with", Selection.NIGHT, Selection.of(a).mode);
        a.pickFamily(3);
        assertEquals("the family changed", 3, Selection.of(a).family);
        assertEquals("and the night stayed", Selection.NIGHT, Selection.of(a).mode);
        assertEquals("the look is the new family's night", UiKit.FAMILIES[3].night, Selection.of(a).id(a));
    }

    @Test public void dayStaysDayAcrossAFamilyChange() {
        MainActivity a = open();
        a.sp.edit().putInt("themeMode", Selection.DAY).commit();
        a.pickFamily(5);
        assertEquals(5, Selection.of(a).family);
        assertEquals("the day stayed", Selection.DAY, Selection.of(a).mode);
        assertEquals(UiKit.FAMILIES[5].day, Selection.of(a).id(a));
    }

    @Test public void followingThePhoneKeepsFollowingIt() {
        MainActivity a = open();
        a.sp.edit().putInt("themeMode", Selection.FOLLOW).commit();
        a.pickFamily(2);
        assertEquals(2, Selection.of(a).family);
        assertEquals("still following the phone, on the new family", Selection.FOLLOW, Selection.of(a).mode);
    }

    @Test public void thePickerDrawsOneRowPerFamilyNotOnePerSide() {
        MainActivity a = open();
        android.widget.LinearLayout root = new android.widget.LinearLayout(a);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        a.settings = new SettingsScreen(a);
        a.settings.lookPage(root);
        android.widget.LinearLayout card = (android.widget.LinearLayout) root.getChildAt(0);
        // the day/night switch, then following the phone, then one row for each family
        assertEquals("one row per family", 2 + UiKit.FAMILIES.length, card.getChildCount());
        assertNotEquals("and the eight families are eight, not sixteen", 2 + UiKit.CHOICES.length, card.getChildCount());
    }
}
