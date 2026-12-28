package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import android.view.View;

import java.time.Duration;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * A theme switch that lands after the screen was rebuilt does not change the theme. The toggle flips its icon at once
 * and writes the selection 200 ms later; a rebuild inside that window let the write land on a screen that had moved on,
 * which is how the picker's segment moved to «نهار» with nobody touching it (videos 6 and 7).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemeToggleLateTest {

    MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
    }

    @Test public void aToggleThatLandsAfterARebuildChangesNothing() {
        int before = Selection.of(a).mode;
        View toggle = a.themeToggle();
        // in the screen, not standing alone: a view outside the hierarchy queues its delayed callback on a run queue
        // that never runs, so the test passed without the callback ever being able to fire
        a.fl.addView(toggle, new android.widget.FrameLayout.LayoutParams(a.dp(48), a.dp(48)));
        toggle.performClick();
        a.render();                                   // the rebuild lands inside the 200 ms window
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
        assertEquals("the stored selection is still the one he had", before, Selection.of(a).mode);
    }
}
