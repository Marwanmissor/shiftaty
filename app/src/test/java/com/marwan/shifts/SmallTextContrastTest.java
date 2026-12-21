package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding 26: small red text was a fixed colour, 0xFFFF5470 at 3.09:1 on white and about 2.84:1 on a light
 * card, where small text needs 4.5:1. The red and amber small text now goes through the skin's readable helper, and
 * this holds it to the floor in every theme, on the card and on the page.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SmallTextContrastTest {

    private static final int RED = 0xFFFF5470, AMBER = 0xFFFF8A3D;

    @Test public void smallRedAndAmberTextClearTheFloorInEveryTheme() {
        MainActivity a = AbsentPayTest.app();
        for (int i = 0; i < UiKit.THEME_TABLE.length; i++) {
            MainActivity.applyTheme(a, i);
            UiKit.Skin sk = UiKit.skin();
            int red = UiKit.readable(RED, sk.card, sk.txt, 4.5);
            int amber = UiKit.readable(AMBER, sk.card, sk.txt, 4.5);
            assertTrue("theme " + i + ": red on the card is " + UiKit.contrast(red, sk.card), UiKit.contrast(red, sk.card) >= 4.5);
            assertTrue("theme " + i + ": amber on the card is " + UiKit.contrast(amber, sk.card), UiKit.contrast(amber, sk.card) >= 4.5);
            assertTrue("theme " + i + ": red on the page is " + UiKit.contrast(UiKit.readable(RED, sk.bg, sk.txt, 4.5), sk.bg),
                    UiKit.contrast(UiKit.readable(RED, sk.bg, sk.txt, 4.5), sk.bg) >= 4.5);
        }
    }
}
