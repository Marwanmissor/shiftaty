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

    @Test public void eachCardTakesItsOwnLooksCorner() {
        java.util.Set<Float> seen = new java.util.HashSet<>();
        for (int i = 0; i < Presets.ALL.length; i++) {
            Presets.Preset p = Presets.ALL[i];
            View card = PresetPicker.card(a, p, i);
            GradientDrawable bg = (GradientDrawable) card.getBackground();
            float want = a.dp(UiKit.themeAt(p.theme).m.radius);
            assertEquals("the card's corner is its look's: " + p.name(), want, bg.getCornerRadius(), 0.51f);
            seen.add(bg.getCornerRadius());
        }
        assertTrue("the cards differ in shape, not only in colour: " + seen, seen.size() >= 4);
    }

    @Test public void noFloorRaisesASharpLook() {
        Presets.Preset ink = null;
        for (Presets.Preset p : Presets.ALL) if (p.theme == UiKit.THEME_INK) ink = p;
        assertTrue("the ink look is on the page", ink != null);
        View card = PresetPicker.card(a, ink, 0);
        float px = ((GradientDrawable) card.getBackground()).getCornerRadius();
        assertTrue("the ink card is sharper than the old 14dp floor: " + px + "px", px < a.dp(14));
    }
}
