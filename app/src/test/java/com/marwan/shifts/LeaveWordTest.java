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

    /** The whole phrase, every count: one shift, one leave day, two, and more, in both languages. */
    @Test public void theWeekPhraseForEveryCount() {
        open("en");
        assertEquals("one shift", "1 shift", TodayScreen.weekPhrase(1, 0));
        assertEquals("two shifts", "2 shifts", TodayScreen.weekPhrase(2, 0));
        assertEquals("one leave day", "1 leave day", TodayScreen.weekPhrase(0, 1));
        assertEquals("two leave days", "2 leave days", TodayScreen.weekPhrase(0, 2));
        assertEquals("both, and each count right", "2 shifts and 1 leave day", TodayScreen.weekPhrase(2, 1));
        assertEquals("both, plural", "3 shifts and 4 leave days", TodayScreen.weekPhrase(3, 4));
        open("ar");
        assertEquals("one shift in Arabic carries no number", "شيفت", TodayScreen.weekPhrase(1, 0));
        assertEquals("one leave day", "إجازة", TodayScreen.weekPhrase(0, 1));
        assertEquals("two", "شيفتين وإجازتين", TodayScreen.weekPhrase(2, 2));
        assertTrue("both, three and up: " + TodayScreen.weekPhrase(3, 4), TodayScreen.weekPhrase(3, 4).contains("إجازات"));
    }
}
