package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class InsightsFrameTest {
    @Test public void frames() throws Exception {
        // family 2 is زمردي (day) and family 4 is AMOLED (night); layouts 2 and 4 are the docked and the transparent
        for (int[] look : new int[][]{{2, 0, 2}, {4, 1, 4}}) {
            MainActivity a = ShotTest.openLookShape("ar", look[0], look[1], look[2]);
            ShotTest.seed(a);
            a.tab = MainActivity.TAB_STATS;
            a.render();
            android.view.View d = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            d.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
            d.layout(0, 0, w, h);
            ThemeShotsTest.shot(a, "insights-fam" + look[0] + "-layout" + look[2]);
        }
    }
}
