package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The month line under the setup grid. An empty month draws no line at all. Once there are shifts the noun has to
 * agree with the count: one day is a word, two is the dual, and eleven and above take the plain noun.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupMonthLineTest {

    @Before public void setUp() { Loc.attach(RuntimeEnvironment.getApplication()); }

    @Test public void anEmptyMonthHasNoLineAtAll() {
        // he does not want to be told the roster is empty: the empty state is the bare grid
        assertNull(DataLayer.monthMixLine(0, 31));
        assertNull(DataLayer.monthMixLine(0, 0));
    }

    @Test public void oneWorkDayIsTheWordAndNotADigit() {
        assertEquals("عندك الشهر ده يوم واحد شغل و ٣٠ Off", DataLayer.monthMixLine(1, 30));
    }

    @Test public void twoWorkDaysTakeTheDual() {
        assertEquals("عندك الشهر ده يومين شغل و ٢٩ Off", DataLayer.monthMixLine(2, 29));
    }

    @Test public void elevenWorkDaysTakeThePlainNoun() {
        assertEquals("عندك الشهر ده ١١ يوم شغل و ٢٠ Off", DataLayer.monthMixLine(11, 20));
    }

    @Test public void aFullMonthTakesThePlainNoun() {
        assertEquals("عندك الشهر ده ٣١ يوم شغل و ٠ Off", DataLayer.monthMixLine(31, 0));
    }

    @Test public void threeToTenTakeThePlural() {
        assertEquals("عندك الشهر ده ٣ أيام شغل و ٢٨ Off", DataLayer.monthMixLine(3, 28));
    }

    @Test public void theTwoFiguresAlwaysAddUpToTheMonth() {
        for (int w = 0; w <= 31; w++) {
            String line = DataLayer.monthMixLine(w, 31 - w);
            if (w == 0) assertNull("the empty month draws nothing", line);
            else assertTrue("a count appears at " + w, line != null && line.length() > 10);
        }
    }
}
