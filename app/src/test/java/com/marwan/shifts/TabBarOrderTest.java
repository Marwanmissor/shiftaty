package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The bottom bar keeps one order in both languages (his voice note, 24 December).
 *
 * It used to mirror: «اليوم» on the right in Arabic and on the left in English. The bar is fixed now, so the tab he
 * reaches for is in the same place whichever language he is reading, and the tap that lands on it lands on it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TabBarOrderTest {

    private static float centreOfFirstTab(String lang) {
        MainActivity a = ShotTest.openQ(lang + "-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = !"en".equals(lang);
        a.tabBar.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(204, android.view.View.MeasureSpec.EXACTLY));
        a.tabBar.layout(0, 0, 1080, 204);
        return a.tabBar.cx(0);
    }

    @Test public void theFirstTabIsInTheSamePlaceInBothLanguages() {
        float ar = centreOfFirstTab("ar");
        float en = centreOfFirstTab("en");
        assertEquals("«اليوم» and Today sit at the same place: " + ar + " against " + en, ar, en, 0.5f);
        // and it is the same edge: the right one, which is where it has always been in Arabic
        assertTrue("the first tab is on the right: " + ar + " of 1080", ar > 540);
    }

    @Test public void aTapOnATabPicksThatTab() {
        MainActivity a = ShotTest.openQ("en-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = false;
        a.tabBar.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(204, android.view.View.MeasureSpec.EXACTLY));
        a.tabBar.layout(0, 0, 1080, 204);
        for (int i = 0; i < 4; i++) {
            assertEquals("the tap on tab " + i + " finds tab " + i, i, a.tabBar.idxAt(a.tabBar.cx(i)));
        }
    }
}
