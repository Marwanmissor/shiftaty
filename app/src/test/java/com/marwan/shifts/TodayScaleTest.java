package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * One ladder, from the layout.
 *
 * Today used to write its four steps out in its own class, and this test existed to keep the two copies equal. The
 * copy is gone (92): every screen reads UiKit's five steps, and those come from the LayoutSpec row the app is on. The
 * guard is now that the ladder climbs in every row and that the app draws the row it is on rather than a literal.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TodayScaleTest {

    @Test public void everyLayoutsLadderClimbs() {
        for (LayoutSpec l : LayoutSpec.ALL)
            assertTrue("display > title > body >= small >= micro in layout " + l.id,
                    l.display > l.title && l.title > l.body && l.body >= l.small && l.small >= l.micro);
    }

    @Test public void theAppDrawsTheLadderOfTheLayoutItIsOn() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        LayoutSpec l = LayoutSpec.at(UiKit.LAYOUT);
        assertEquals("display", l.display, UiKit.T_DISPLAY);
        assertEquals("title", l.title, UiKit.T_TITLE);
        assertEquals("body", l.body, UiKit.T_BODY);
        assertEquals("small", l.small, UiKit.T_SMALL);
        assertEquals("micro", l.micro, UiKit.T_MICRO);
    }
}
