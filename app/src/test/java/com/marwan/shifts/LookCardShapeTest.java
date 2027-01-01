package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.GradientDrawable;
import android.view.View;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A card on the look page is drawn with the corner of the look it shows. Before this, every card took a floored
 * radius, so the six looks had one card shape between them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LookCardShapeTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @org.junit.After public void real() { TestClock.real(); }

    /** Six cards, and no two of them draw a day, a shift and a bar the same way: the theme is a shape and not a tint. */
    @Test public void everyThemeDrawsItsOwnCard() {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int f = 0; f < UiKit.FAMILIES.length; f++) {
            StringBuilder b = new StringBuilder();
            tree(PresetPicker.card(a, f), b);
            seen.add(b.toString());
        }
        assertEquals("six themes, six builds, with every colour left out of the comparison", 6, seen.size());
    }

    private static void tree(View v, StringBuilder b) {
        b.append(v.getClass().getSimpleName()).append(v.getLayoutParams() == null ? "" : v.getLayoutParams().width + "x" + v.getLayoutParams().height);
        if (v.getBackground() != null) b.append(v.getBackground().getClass().getSimpleName());
        if (v.getBackground() instanceof GradientDrawable) b.append(((GradientDrawable) v.getBackground()).getCornerRadius());
        if (v instanceof android.view.ViewGroup) {
            b.append('(');
            for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) tree(((android.view.ViewGroup) v).getChildAt(i), b);
            b.append(')');
        }
    }
}
