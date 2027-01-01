package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The arrangements went from seven to six when the stacked pair was killed, so a saved ordinal from before that means
 * a different shape: the centred pair read as the compact badge, the compact badge as the strip. The saved number is
 * moved once, the way the families were.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ShapeMigrationTest {

    private SharedPreferences sp;

    @Before public void fresh() {
        sp = Selection.prefs(RuntimeEnvironment.getApplication());
        sp.edit().clear().commit();
    }

    private LayoutSpec.MeterStyle read(int saved) {
        sp.edit().remove("metSix").putInt(Shape.K_METER, saved).commit();
        Shape.read(sp);
        return stored();
    }

    /** The number as it is saved: what the page draws is the theme's own meter, so the saved one is read directly. */
    private LayoutSpec.MeterStyle stored() { return LayoutSpec.MeterStyle.values()[sp.getInt(Shape.K_METER, 0)]; }

    @Test public void theOldSevenLandOnTheSix() {
        assertEquals("the ring keeps its place", LayoutSpec.MeterStyle.RING, read(0));
        assertEquals("the bars keep theirs", LayoutSpec.MeterStyle.BARS, read(1));
        assertEquals("the side pair keeps its", LayoutSpec.MeterStyle.PAIR_SIDE, read(2));
        assertEquals("the stacked pair he killed lands on the side pair", LayoutSpec.MeterStyle.PAIR_SIDE, read(3));
        assertEquals("the centred pair is the centred pair, not the compact badge", LayoutSpec.MeterStyle.PAIR_CENTER, read(4));
        assertEquals("the compact badge is the compact badge, not the strip", LayoutSpec.MeterStyle.COMPACT, read(5));
        assertEquals("the strip is the strip", LayoutSpec.MeterStyle.SEGMENTS, read(6));
    }

    private LayoutSpec.MeterStyle readAgain() { Shape.read(sp); return stored(); }

    @Test public void theMoveHappensOnce() {
        read(4);
        sp.edit().putInt(Shape.K_METER, 4).commit();
        assertEquals("a number saved after the move is read as it is", LayoutSpec.MeterStyle.COMPACT, readAgain());
    }
}
