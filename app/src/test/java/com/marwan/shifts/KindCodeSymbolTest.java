package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * D and N are the shift's own symbols in both languages (reviewer item 10, his decision of 23 Dec).
 *
 * kindCode translated them to د and ن in Arabic, so the same shift read D on the roster and د on Today.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class KindCodeSymbolTest {

    @Test public void theCodeIsTheSameSymbolInArabic() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertEquals("the day shift is D in Arabic too", "D", TodayScreen.kindCode(0));
        assertEquals("and the night shift is N", "N", TodayScreen.kindCode(1));
    }

    @Test public void theOtherKindsKeepTheirOwnLetter() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertEquals(MainActivity.KIND_NAME[5], TodayScreen.kindCode(5));
        assertEquals(MainActivity.KIND_NAME[8], TodayScreen.kindCode(8));
    }
}
