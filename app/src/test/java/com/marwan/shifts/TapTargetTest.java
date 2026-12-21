package com.marwan.shifts;

import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A finger needs 48dp. The app's pills and rows were 44 and 46, which is under the platform minimum and is what
 * the reviewers meant by touch targets.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class TapTargetTest {

    @Test public void aPillIsAtLeastFortyEightDp() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        TextView p = a.pill("تمام", UiKit.skin().acc, true);
        // measured the way the screen measures it: the view cannot come out shorter than its own minimum
        p.measure(android.view.View.MeasureSpec.makeMeasureSpec(a.dp(200), android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED));
        assertTrue("a pill is 48dp tall or more, measured " + p.getMeasuredHeight() + "px at " + a.getResources().getDisplayMetrics().density + "x",
                p.getMeasuredHeight() >= a.dp(48));
    }

    @Test public void theUnitOfADpIsWhatTheScreenSaysItIs() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // 411dp wide at xxhdpi is 1233px: the assertion above is only meaningful if dp() is the real density
        assertEquals(3.0f, a.getResources().getDisplayMetrics().density, 0.01f);
    }
}
