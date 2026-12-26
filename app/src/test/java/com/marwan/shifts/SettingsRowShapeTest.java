package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.LinearLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A settings row is as tall as its look's spacing and separated the way its look separates: a ruled look by a hairline
 * of its own thickness, a flat look by space. Before this the row was 12dp of padding and a one pixel line in every
 * look, and the metrics' own rules flag was read by nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SettingsRowShapeTest {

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

    private void on(int theme) { UiKit.applyTheme(a, theme); }

    @Test public void aRowTakesItsLooksSpacingAndRule() {
        int[][] themes = {{UiKit.THEME_INK}, {UiKit.THEME_CLINICAL}, {UiKit.THEME_PAPER}};
        java.util.Set<String> shapes = new java.util.HashSet<>();
        for (int[] t : themes) {
            on(t[0]);
            UiKit.Metrics m = UiKit.themeAt(t[0]).m;
            LinearLayout row = s.sheetRow(-1, "عنوان", "شرح", null, null);
            assertEquals("the row's vertical padding is the look's", a.dp(Math.max(6, m.cardPadY)), row.getPaddingTop());
            View line = s.rowLine();
            int h = line.getLayoutParams().height;
            if (m.rules) assertEquals("a ruled look draws its own rule", Math.max(1, a.dp(m.rule)), h);
            else assertEquals("a flat look separates with space", 0, h);
            shapes.add(row.getPaddingTop() + "/" + h);
        }
        assertTrue("the looks do not share one row shape: " + shapes, shapes.size() >= 2);
    }
}
