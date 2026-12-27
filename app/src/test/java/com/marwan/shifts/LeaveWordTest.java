package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** A count of leave days reads as one phrase: one leave day, two days, and Arabic's own dual and plural. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeaveWordTest {

    private MainActivity open(String lang) {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("lang", lang).commit();
        Loc.attach(a);
        return a;
    }

    @Test public void english() {
        open("en");
        assertEquals("one leave day, not \"1 leave days\"", "1 leave day", TodayScreen.leaveWord(1));
        assertEquals("two stay plural", "2 leave days", TodayScreen.leaveWord(2));
        assertEquals("and five", "5 leave days", TodayScreen.leaveWord(5));
    }

    @Test public void arabic() {
        open("ar");
        assertEquals("one", "إجازة", TodayScreen.leaveWord(1));
        assertEquals("two takes the dual, with no number in front of it", "إجازتين", TodayScreen.leaveWord(2));
        assertTrue("three to ten take the plural: " + TodayScreen.leaveWord(3),
                TodayScreen.leaveWord(3).contains("إجازات"));
        assertEquals("eleven and over take the singular again", "١١ إجازة", TodayScreen.leaveWord(11));
    }
}
