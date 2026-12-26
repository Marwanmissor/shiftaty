package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The month grid takes its shape from the look, instead of every look's month being one 16dp cell. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CalendarCellShapeTest {

    @Test public void everyLookDrawsItsOwnCell() {
        Context ctx = RuntimeEnvironment.getApplication();
        int[][] pairs = {
                {UiKit.THEME_INK, UiKit.M_INK.radiusSmall, UiKit.M_INK.radiusPill},
                {UiKit.THEME_CLINICAL, UiKit.M_CLINICAL.radiusSmall, UiKit.M_CLINICAL.radiusPill},
        };
        java.util.Set<String> shapes = new java.util.HashSet<>();
        for (int[] p : pairs) {
            UiKit.applyTheme(ctx, p[0]);
            assertEquals("the cell's corner is the look's own", p[1], CalendarScreen.cellCorner());
            assertEquals("the cell's surface corner is the look's own", p[2], CalendarScreen.cellPill());
            shapes.add(p[1] + "/" + p[2]);
        }
        assertTrue("two looks draw two different cells: " + shapes, shapes.size() == 2);
    }
}
