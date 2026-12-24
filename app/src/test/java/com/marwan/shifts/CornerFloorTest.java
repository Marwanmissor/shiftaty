package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * No theme is drawn square (his voice note, 24 December: soften the sharp corners in every theme).
 *
 * The flat directions were square by design and the month grid's cells went through that clamp, so the biggest
 * surface on the screen was the sharpest. One floor, the same in every direction.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CornerFloorTest {

    @Test public void theFloorIsTheSameInEveryTheme() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        for (int t = 0; t < 14; t++) {
            UiKit.applyTheme(RuntimeEnvironment.getApplication(), t);
            int r = UiKit.rr(2);
            assertTrue("theme " + t + " draws nothing sharper than the floor", r >= UiKit.RADIUS_FLOOR);
            assertEquals("and a larger radius is kept as asked", 24, UiKit.rr(24));
            assertTrue("the box helper has a floor too", UiKit.soft(2) >= UiKit.RADIUS_FLOOR);
        }
    }

    @Test public void aWorkTypeTagIsAPillToo() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        for (int t = 0; t < 14; t++) {
            UiKit.applyTheme(RuntimeEnvironment.getApplication(), t);
            android.widget.TextView tag = a.tagView("تعاقد");
            android.graphics.drawable.Drawable bg = tag.getBackground();
            assertTrue("the tag carries its own surface", bg instanceof android.graphics.drawable.GradientDrawable);
            float r = ((android.graphics.drawable.GradientDrawable) bg).getCornerRadius();
            assertTrue("theme " + t + " rounds the tag to the floor, got " + r,
                    r >= RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density * UiKit.RADIUS_FLOOR - 1f);
        }
    }

    @Test public void aSettingsChipIsAPillAsWell() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        SettingsScreen s = new SettingsScreen(a);
        float density = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density;
        android.widget.TextView chip = (android.widget.TextView) s.chip("تعاقد", null);
        float r = ((android.graphics.drawable.GradientDrawable) chip.getBackground()).getCornerRadius();
        assertTrue("the chip is rounded to the floor, got " + r, r >= density * UiKit.RADIUS_FLOOR - 1f);
    }
}
