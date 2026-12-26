package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Every corner is the look's own. This replaces the old floor test: he asked on 24 December for no theme to be drawn
 * sharp, and the answer then was one floor of 14dp in every direction - which is what made a chip the same shape in
 * all six looks. He has since asked for every theme to have its own shape, so the floor is gone and each look draws
 * the corner its own metrics name. A sharp look is allowed to be sharp; nothing is raised to a floor any more.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LookCornerTest {

    private static float density() {
        return RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density;
    }

    @Test public void theTagTakesItsLooksCorner() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        java.util.Set<Float> seen = new java.util.HashSet<>();
        for (int t = 0; t < 14; t++) {
            UiKit.applyTheme(RuntimeEnvironment.getApplication(), t);
            TextView tag = a.tagView("تعاقد");
            assertTrue("the tag carries its own surface", tag.getBackground() instanceof GradientDrawable);
            float r = ((GradientDrawable) tag.getBackground()).getCornerRadius();
            float want = density() * UiKit.themeAt(t).m.radiusPill;
            assertEquals("theme " + t + " rounds the tag to its own corner", want, r, 1.5f);
            seen.add(want);
        }
        assertTrue("the looks do not share one tag shape: " + seen, seen.size() >= 3);
    }

    @Test public void aSettingsChipTakesItsLooksCorner() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        SettingsScreen s = new SettingsScreen(a);
        java.util.Set<Float> seen = new java.util.HashSet<>();
        for (int t = 0; t < 14; t++) {
            UiKit.applyTheme(RuntimeEnvironment.getApplication(), t);
            TextView chip = (TextView) s.chip("تعاقد", null);
            float r = ((GradientDrawable) chip.getBackground()).getCornerRadius();
            float want = density() * UiKit.themeAt(t).m.radiusPill;
            assertEquals("theme " + t + " rounds the chip to its own corner", want, r, 1.5f);
            seen.add(want);
        }
        assertTrue("the looks do not share one chip shape: " + seen, seen.size() >= 3);
    }
}
