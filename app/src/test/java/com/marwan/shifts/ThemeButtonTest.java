package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The theme switch is in the toolbar of every screen (his list of 24 December, item 5).
 *
 * The shared header already carries it beside the screen's own buttons, and Today carries the moon. This holds it
 * there: a tab that lost it would be a tab where changing the look means opening settings first.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemeButtonTest {

    private static boolean hasToggle(View v) {
        if (v instanceof UiKit.ThemeToggle) return true;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (hasToggle(((ViewGroup) v).getChildAt(i))) return true;
        return false;
    }

    /** Today switches the look with its moon, the other three with the header's own switch: both are the theme control */
    private static boolean hasMoonSwitch(View v, String desc) {
        if (v.getContentDescription() != null && desc.contentEquals(v.getContentDescription()) && v.isClickable()) return true;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (hasMoonSwitch(((ViewGroup) v).getChildAt(i), desc)) return true;
        return false;
    }

    @Test public void everyTabCarriesTheThemeSwitch() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        for (int tab = 0; tab < 4; tab++) {
            a.tab = tab;
            a.render();
            View root = a.getWindow().getDecorView();
            assertNotNull("tab " + tab + " drew", root);
            boolean ok = hasToggle(root) || hasMoonSwitch(root, Loc.s(R.string.awake_hint));
            assertTrue("tab " + tab + " carries a theme switch", ok);
        }
    }

    @Test public void theSwitchChangesTheSide() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.tab = 1;
        a.render();
        boolean before = a.LIGHT;
        a.switchTheme(!before);
        assertTrue("the side changed: " + before + " -> " + a.LIGHT, a.LIGHT != before);
    }
}
