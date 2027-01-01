package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Twelve of the twenty looks preview in a palette that is not one of the six families, and the picker asked
 * familyOf(theme) instead of the family the look declares: the lookup answered -1, so the tick never appeared on those
 * looks, and tapping one saved family -1, which Selection refused by falling back to AMOLED. The palette moved to
 * black on a look that was only supposed to move the shape.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PresetTickTest {

    private static boolean hasTick(View v) {
        if (v instanceof Glyphs.Icon && ((Glyphs.Icon) v).kind == Glyphs.CHECK) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (hasTick(g.getChildAt(i))) return true;
        }
        return false;
    }

    @Test public void oneTapTakesTheColoursAndTheShape() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        for (int f = 0; f < UiKit.FAMILIES.length; f++) {
            PresetPicker.card(a, f).performClick();
            assertEquals("the colours are the theme's", f, Selection.of(a).family);
            assertEquals("and so is the shape", f, Shape.of(a).layout);
            assertEquals("and the page draws it", f, Face.now());
            assertTrue("the theme he is on wears the tick", hasTick(PresetPicker.card(a, f)));
        }
    }

    /** The old colour cards moved the palette alone: such a save opens on the theme's own shape now. */
    @Test public void aThemeSavedWithAnothersShapeTakesItsOwn() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        new Shape(4, LayoutSpec.MeterStyle.BARS).save(a.sp);
        new Selection(2, Selection.NIGHT).save(a.sp);
        assertEquals(2, Shape.of(a).layout);
        assertEquals(LayoutSpec.MeterStyle.RING, Shape.of(a).meter);
    }

    /** A shape from the longer list was picked by hand, so it stays. */
    @Test public void aShapePickedByHandStays() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        Presets.applyShape(a, Presets.ALL[7]);
        new Selection(2, Selection.NIGHT).save(a.sp);
        assertEquals(7, Shape.of(a).layout);
    }
}
