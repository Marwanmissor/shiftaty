package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The prayer time as the screen prints it. An Arabic line read "7:04 م": Latin digits beside an Arabic meridiem,
 * while every other time in the app is printed in the phone's own numerals.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class PrayerDigitsTest {

    @Test public void anArabicTimeUsesArabicDigits() {
        assertFalse("the Arabic screen is the one under test", Loc.en);
        String t = Prayer.fmt12("07:04", true);
        assertEquals("٧:٠٤ ص", t);
        assertFalse("no Latin digit is left in it", t.matches(".*[0-9].*"));
    }

    @Test public void anEnglishTimeStaysLatin() {
        assertEquals("7:04 PM", Prayer.fmt12("19:04", false));
    }
}
