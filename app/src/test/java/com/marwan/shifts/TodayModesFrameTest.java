package com.marwan.shifts;

import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Today in the three surface modes, drawn for the eye: one panel, stacked cards, and a ruled sheet. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodayModesFrameTest {

    @Test public void frames() throws Exception {
        // layouts 4 (one panel), 2 (stacked cards) and 8 (ruled sheet), in زمردي day and in AMOLED night
        int[][] cases = {{2, 0, 2}, {2, 0, 8}, {4, 1, 4}, {4, 1, 2}};
        for (int[] c : cases) {
            MainActivity a = ShotTest.openLookShape("ar", c[0], c[1], c[2]);
            ShotTest.seed(a);
            ShotTest.workToday(a);
            a.tab = MainActivity.TAB_TODAY;
            a.render();
            View d = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            d.layout(0, 0, w, h);
            ThemeShotsTest.shot(a, "today-fam" + c[0] + "-layout" + c[2]);
        }
    }
}
