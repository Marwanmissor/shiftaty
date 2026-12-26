package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The centred pair has to be a different shape from the side pair, not the same two rings moved. This pins the shape:
 * half rings for the centre, full rings for the side, so a later tidy-up cannot quietly put the rings back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PairCenterShapeTest {

    private static int count(View v, Class<?> type) {
        int n = type.isInstance(v) ? 1 : 0;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += count(g.getChildAt(i), type);
        }
        return n;
    }

    private static int[] shape(LayoutSpec.MeterStyle style) {
        LayoutSpec.MeterStyle was = UiKit.METER;
        try {
            MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
            ShotTest.seed(a);
            UiKit.METER = style;
            a.render();
            View root = a.getWindow().getDecorView();
            return new int[]{count(root, HospitalMeter.Gauge.class), count(root, Glass.Ring.class)};
        } finally {
            UiKit.METER = was;
        }
    }

    @Test public void centredPairDrawsHalfRings() {
        int[] s = shape(LayoutSpec.MeterStyle.PAIR_CENTER);
        assertEquals("half rings in the centred pair", 2, s[0]);
        assertEquals("no full rings in the centred pair", 0, s[1]);
    }

    @Test public void sidePairKeepsFullRings() {
        int[] s = shape(LayoutSpec.MeterStyle.PAIR_SIDE);
        assertEquals("full rings in the side pair", 2, s[1]);
        assertEquals("no half rings in the side pair", 0, s[0]);
    }
}
