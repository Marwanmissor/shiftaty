package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The copy of the six strings the release review found, held in both languages. Two of them were not wording at all:
 * the English s123 had its inner quotes unescaped, so the quote marks closed the string and the words after them lost
 * their spacing, and the English wire_month_story said "Month shift" where his Arabic already said «الشهر كله».
 * The rest is his own spelling: «شيفتات» everywhere else in the app, and the two hospitals spelled «مستشفيتين» in
 * travel_gap_row already.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class StringCopyTest {

    static String s(int id) { return RuntimeEnvironment.getApplication().getString(id); }

    static String en(int id) {
        RuntimeEnvironment.setQualifiers("en-rUS-w411dp-h891dp-xxhdpi");
        String out = RuntimeEnvironment.getApplication().getString(id);
        RuntimeEnvironment.setQualifiers("ar-rEG-w411dp-h891dp-xxhdpi");
        return out;
    }

    @Test public void theEnglishCompareLineKeepsItsQuoteMarks() {
        String t = en(R.string.s123);
        assertTrue("the tab's name is in quotes: " + t, t.contains("\"Actual roster\""));
        assertTrue("and the words after the quote are not run together: " + t, t.contains("tab, then compare."));
    }

    @Test public void hisArabicSpellsShiftsWithTheYeh() {
        assertEquals("يلا بينا نحط الشيفتات", s(R.string.roster_start_shifts));
        assertEquals("لسه مفيش شيفتات", s(R.string.today_no_shifts));
    }

    @Test public void twoHospitalsAreSpelledTheSameEverywhere() {
        assertEquals("مستشفيتين", s(R.string.roster_hosp_2));
        assertTrue("and travel_gap_row already says so",
                s(R.string.travel_gap_row).contains("مستشفتين"));
    }

    @Test public void theMonthLineSaysTheWholeMonth() {
        assertEquals("Full month", en(R.string.wire_month_story));
        assertEquals("الشهر كله", s(R.string.wire_month_story));
    }

    @Test public void theSetupMonthLineSaysTheFirstMonthInBothLanguages() {
        assertTrue("English: " + en(R.string.setup_month_needed),
                en(R.string.setup_month_needed).contains("the first month's shifts"));
        assertTrue("Arabic: " + s(R.string.setup_month_needed),
                s(R.string.setup_month_needed).contains("الشهر الأول"));
    }
}
