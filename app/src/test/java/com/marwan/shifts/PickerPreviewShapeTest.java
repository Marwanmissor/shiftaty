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

import java.util.HashSet;
import java.util.Set;

/**
 * The look page's cards draw their preview in the preset's own shape, and a miniature stays a miniature: the pill
 * corner is the preset's, capped at 8. He compares two looks side by side on this page, so a fixed 8 made a sharp
 * look's preview as round as a soft one's.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PickerPreviewShapeTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @org.junit.After public void real() { TestClock.real(); }

    private static void corners(View v, Set<Float> out) {
        if (v.getBackground() instanceof GradientDrawable) out.add(((GradientDrawable) v.getBackground()).getCornerRadius());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) corners(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void thePreviewPillIsThePresetsOwn() {
        Set<Integer> shapes = new HashSet<>();
        for (Presets.Preset p : Presets.ALL) {
            UiKit.applyTheme(a, p.theme);
            int want = Math.min(8, UiKit.themeAt(p.theme).m.radiusPill);
            assertEquals("the preview pill is the preset's, capped at 8: " + p.name(), want, PresetPicker.previewPill(p));
            shapes.add(want);
        }
        assertTrue("the cards do not all preview one shape: " + shapes, shapes.size() >= 2);
    }
}
