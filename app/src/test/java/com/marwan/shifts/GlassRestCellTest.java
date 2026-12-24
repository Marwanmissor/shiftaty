package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * A rest day is a cell like any other, so its fill has to be a step below the card it sits on. By day it was #F4F7FB
 * on a white card: the cell was drawn and could not be seen, so the month read as a hole rather than as a day off (the
 * Liquid Glass day frame, 24 December). The step is measured in L*, which is what an eye reads on a large flat shape;
 * a contrast ratio cannot tell two darks apart and called the night side's 1.4 L* a pass.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class GlassRestCellTest {

    static double lin(int c) {
        double v = c / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    /** The lightness of a colour in L*: 0 is black, 100 is white. */
    static double lstar(int col) {
        double y = 0.2126 * lin((col >> 16) & 255) + 0.7152 * lin((col >> 8) & 255) + 0.0722 * lin(col & 255);
        return y > 0.008856 ? 116 * Math.cbrt(y) - 16 : 903.3 * y;
    }

    @Test public void theRestCellSitsAStepBelowTheCardOnBothSides() {
        // the day side needs the bigger step: the same number of L* is a smaller share of a light ground's lightness
        // than of a dark one, which is why 2.9 L* by day was invisible and 1.4 L* at night was not
        int[][] want = {{UiKit.THEME_GLASS_DAY, 5}, {UiKit.THEME_GLASS_NIGHT, 2}};
        for (int[] w : want) {
            int[] p = UiKit.palette(RuntimeEnvironment.getApplication(), w[0]);
            double step = lstar(p[1]) - lstar(p[10]);
            assertTrue("theme " + w[0] + ": the rest cell is recessed by " + step + " L*", step >= w[1]);
            double ink = UiKit.contrast(p[5], p[10]);
            assertTrue("theme " + w[0] + ": and its label reads on it (" + ink + ")", ink >= 4.5);
        }
    }
}
