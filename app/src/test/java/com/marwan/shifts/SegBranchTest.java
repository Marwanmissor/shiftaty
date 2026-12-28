package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Which branch draws the segmented control's lens: the control language, or the theme's flat branch. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SegBranchTest {
    @Test public void which() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        System.out.println("SEG lang=" + Ctrl.LANG + " on=" + Ctrl.on() + " flat=" + a.skin().m.flat
                + " radius=" + a.skin().m.radius + " corner=" + Ctrl.CORNER);
    }
}
