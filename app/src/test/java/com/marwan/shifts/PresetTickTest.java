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

    @Test public void lookEightWearsItsTickAndLeavesThePaletteAlone() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        Presets.Preset p = Presets.ALL[7];               // look #8, a palette outside the six families
        assertEquals("the look's own family is the first one", 0, p.family);
        assertEquals("and its theme is not a family theme", -1, Selection.familyOf(p.theme));

        // the palette he is on is the look's own family, and the shape is the look's: then the card must wear the tick
        new Selection(p.family, Selection.DAY).save(a.sp);
        Presets.applyShape(a, p);
        assertEquals("the shape is the look's own", p.layout, Shape.of(a).layout);
        View card = PresetPicker.card(a, p, 7);
        assertNotNull("the card is built", card);
        assertTrue("the look he is on wears the tick", hasTick(card));

        int before = Selection.of(a).family;
        card.performClick();
        assertEquals("tapping it keeps the palette he was on", before, Selection.of(a).family);
        assertTrue("and never falls back to AMOLED", Selection.of(a).family != 4);
    }
}
