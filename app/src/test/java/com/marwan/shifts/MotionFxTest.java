package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.PowerManager;
import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * How the app moves, and when it must not.
 *
 * The motion has to feel alive under the finger, and it must not cost a theme its character or a phone its battery:
 * AMOLED keeps its true black and, since the sealed plan of 27 December, its motion too; the two high-contrast themes
 * keep their stillness, and a phone in power save does not
 * animate at all. The haptics are four answers with the API 30 constants and a fallback below it, and none of them may
 * throw on any SDK this app runs on.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MotionFxTest {

    static MainActivity open() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        return a;
    }

    @Test public void theThemesThatMustNotGlowDoNotMove() {
        MainActivity a = open();
        // The rule this replaces was "AMOLED keeps its stillness". The sealed plan makes AMOLED the default look and
        // says it keeps full motion; the stillness belongs to the two high-contrast looks below.
        UiKit.applyTheme(a, UiKit.THEME_AMOLED);
        assertEquals("AMOLED keeps its true black and its motion", 1f, MotionFx.animScale(a), 0.0001f);
        UiKit.applyTheme(a, UiKit.THEME_HIGH_CONTRAST);
        assertEquals("high contrast", 0f, MotionFx.animScale(a), 0.0001f);
        UiKit.applyTheme(a, UiKit.THEME_HIGH_CONTRAST_NIGHT);
        assertEquals("high contrast at night", 0f, MotionFx.animScale(a), 0.0001f);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        assertEquals("and the ordinary themes move", 1f, MotionFx.animScale(a), 0.0001f);
        UiKit.applyTheme(a, UiKit.THEME_PAPER_NIGHT);
        assertEquals("every ordinary theme, not only one", 1f, MotionFx.animScale(a), 0.0001f);
    }

    @Test public void aPhoneInPowerSaveDoesNotAnimate() {
        MainActivity a = open();
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        PowerManager pm = (PowerManager) a.getSystemService(Context.POWER_SERVICE);
        Shadows.shadowOf(pm).setIsPowerSaveMode(true);
        assertEquals("no motion on power save", 0f, MotionFx.animScale(a), 0.0001f);
        assertFalse(MotionFx.on(a));
        Shadows.shadowOf(pm).setIsPowerSaveMode(false);
        assertTrue(MotionFx.on(a));
    }

    @Test public void aDurationIsNeverZeroEvenWithMotionOff() {
        MainActivity a = open();
        UiKit.applyTheme(a, UiKit.THEME_HIGH_CONTRAST);
        assertEquals("an animation still gets a duration it can run with", 1, MotionFx.ms(a, 460));
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        assertEquals("and the real one when motion is wanted", 460, MotionFx.ms(a, 460));
    }

    @Test public void theFieldShakesWhenMotionIsOnAndNotWhenItIsOff() {
        MainActivity a = open();
        TextView field = new TextView(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        MotionFx.shake(field);
        assertTrue("it moved: " + field.getTranslationX(), field.getTranslationX() != 0f);
        field.setTranslationX(0f);
        UiKit.applyTheme(a, UiKit.THEME_HIGH_CONTRAST_NIGHT);
        MotionFx.shake(field);
        assertEquals("and it does not move in a theme that must not", 0f, field.getTranslationX(), 0.0001f);
    }

    /** Every haptic on every SDK this app runs on, and none of them throws. */
    @Test public void theHapticsNeverThrow() {
        MainActivity a = open();
        TextView v = new TextView(a);
        MotionFx.tap(v);
        MotionFx.confirm(v);
        MotionFx.reject(v);
        MotionFx.longPress(v);
        MotionFx.refuse(v);
        MotionFx.press(v);
        v.dispatchTouchEvent(android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_DOWN, 0f, 0f, 0));
        v.dispatchTouchEvent(android.view.MotionEvent.obtain(0, 10, android.view.MotionEvent.ACTION_UP, 0f, 0f, 0));
    }
}
