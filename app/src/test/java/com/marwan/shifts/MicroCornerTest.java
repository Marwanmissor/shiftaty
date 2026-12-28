package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The small surfaces move with the look too: the back button, the export sheet's secondary action, the settings board's
 * micro corners. They were fixed numbers (11, 12, 8, 6, 16, 18, 14) and were the last round things on a sharp look.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MicroCornerTest {

    private MainActivity a;
    private SettingsScreen s;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        s = new SettingsScreen(a);
    }

    @org.junit.After public void real() { TestClock.real(); }

    private static float cornerOf(View v) {
        if (v.getBackground() instanceof GradientDrawable) return ((GradientDrawable) v.getBackground()).getCornerRadius();
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                float f = cornerOf(((ViewGroup) v).getChildAt(i));
                if (f > 0) return f;
            }
        }
        return -1;
    }

    @Test public void theSmallSurfacesTakeTheirLook() {
        java.util.Set<String> shapes = new java.util.HashSet<>();
        for (int t : new int[]{UiKit.THEME_INK, UiKit.THEME_GLASS_DAY, UiKit.THEME_CLINICAL}) {
            UiKit.applyTheme(a, t);
            UiKit.Metrics m = UiKit.themeAt(t).m;
            float back = cornerOf(s.backButton());
            assertEquals("the back button is the look's small corner", a.dp(m.radiusSmall), back, 0.51f);
            android.graphics.drawable.Drawable outline = a.outline();
            assertTrue("the export sheet's second action carries its own surface", outline instanceof Glass.Soft);
            // the look's own corner, capped at 30% of the box: a short action is never a pill (his rule, 27 December)
            float secondary = ((Glass.Soft) outline).cornerFor(a.dp(200), a.dp(44));
            float want = Math.min(a.dp(m.radius), a.dp(44) * 0.3f);
            assertEquals("the export sheet's second action is the look's corner, capped", want, secondary, 1.51f);
            shapes.add(back + "/" + secondary);
        }
        assertTrue("the looks do not share one small shape: " + shapes, shapes.size() >= 2);
    }
}
