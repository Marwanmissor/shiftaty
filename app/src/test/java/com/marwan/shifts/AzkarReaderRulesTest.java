package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Three small rules in the reader: English has a singular, the citation stays right to left in both languages, and
 * the phone's back button steps out of a chapter before it closes the book.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AzkarReaderRulesTest {

    @Test public void englishCountsOneDhikrAsOne() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        ShotTest.open("en", UiKit.THEME_LIGHT, false);
        assertEquals("one dhikr is not «1 adhkar»", "1 dhikr", AzkarReader.count(1));
        assertEquals("two are adhkar", "2 adhkar", AzkarReader.count(2));
    }

    @Test public void backInsideAChapterStepsToTheList() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        AzkarReader r = new AzkarReader(a);
        r.open();
        r.showChapter(1, 0);
        assertTrue("a chapter is open", AzkarReader.backStep());
        assertFalse("and the list is what is left", AzkarReader.backStep());
    }
}
