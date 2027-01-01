package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The month takes its shape from the theme, and the shift's code is large enough to read in every one of them. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CalendarCellShapeTest {

    private static MainActivity month(int family, int mode) {
        MainActivity a = ShotTest.openLook("ar-rEG", family, mode);
        ShotTest.seed(a);
        a.tab = 1;
        a.render();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(a.dp(411), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(891), View.MeasureSpec.EXACTLY));
        root.layout(0, 0, a.dp(411), a.dp(891));
        return a;
    }

    @Test public void onlyGlassDrawsCircles() {
        for (int f = 0; f < UiKit.FAMILIES.length; f++) {
            MainActivity a = month(f, Selection.NIGHT);
            for (View c : a.cellViews.values())
                assertEquals("theme " + f, f == Face.GLASS, ((CalendarScreen.SquareCell) c).round);
        }
    }

    @Test public void theCodeIsReadAtArmsLength() {
        for (int f = 1; f < UiKit.FAMILIES.length; f++) {
            MainActivity a = month(f, Selection.NIGHT);
            int seen = 0;
            for (View c : a.cellViews.values()) {
                ViewGroup g = (ViewGroup) c;
                if (g.getChildCount() < 2 || !(g.getChildAt(1) instanceof TextView)) continue;
                TextView t = (TextView) g.getChildAt(1);
                if (!t.getText().toString().equals("D") && !t.getText().toString().equals("N")) continue;
                seen++;
                float sp = t.getTextSize() / a.getResources().getDisplayMetrics().scaledDensity;
                assertTrue("theme " + f + " draws the code at " + sp + "sp", sp >= 13f);
            }
            assertTrue("theme " + f + " drew shifts", seen > 5);
        }
    }

    /** Ink on its own ground, at the body-text floor, on both sides of every theme and for every hospital colour. */
    @Test public void theCodeReadsOnItsDay() {
        for (int f = 1; f < UiKit.FAMILIES.length; f++)
            for (int mode = Selection.DAY; mode <= Selection.NIGHT; mode++) {
                MainActivity a = ShotTest.openLook("ar-rEG", f, mode);
                for (int c : a.PALETTE) {
                    int col = a.matte(c);
                    double k = UiKit.contrast(Face.codeInk(f, a.sk(), col, false), Face.surface(f, a.sk(), col, true));
                    assertTrue("theme " + f + "/" + mode + " " + Integer.toHexString(col) + " " + k, k >= 4.5);
                }
                double r = UiKit.contrast(Face.codeInk(f, a.sk(), a.sk().muted, true), Face.surface(f, a.sk(), 0, false));
                assertTrue("a rest day's word in theme " + f + "/" + mode + ": " + r, r >= 4.5);
            }
    }
}
