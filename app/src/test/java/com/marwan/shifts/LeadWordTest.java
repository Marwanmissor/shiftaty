package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * One hour is written as a count in English and as a word in Arabic (the beta4 work order, item 2).
 *
 * The chip and the notification both read this line, and the English values file answers the one-hour key with the
 * bare word «hours»: the chip said «hours» and the notification said "Shift in hours" where it meant "1 h".
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeadWordTest {

    @Test public void oneHourReadsAsACountInEnglish() {
        ShotTest.open("en", UiKit.THEME_LIGHT, false);
        assertEquals("1 h", Reminder.leadWord(60));
        assertEquals("2 h", Reminder.leadWord(120));
        assertEquals("3 h", Reminder.leadWord(180));
        assertEquals("12 h", Reminder.leadWord(720));
    }

    @Test public void oneHourReadsAsAWordInArabic() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertEquals("ساعة", Reminder.leadWord(60));
        assertEquals("ساعتين", Reminder.leadWord(120));
        assertEquals("٣ ساعات", Reminder.leadWord(180));
        assertEquals("١٢ ساعة", Reminder.leadWord(720));
    }

    @Test public void minutesStayMinutes() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertEquals("٤٥ دقيقة", Reminder.leadWord(45));
    }
}
