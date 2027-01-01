package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * W1: the two readers keep his place in one key, in two shapes - the text reader writes "surah|ayah" and the mushaf
 * writes "page|surah|ayah" - and the text reader's own reader of that key understood only the first shape. Opening the
 * text after the mushaf put him back on the first ayah of the first surah.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class QuranPositionTest {

    @Test public void theMushafsOwnPlaceOpensTheTextAtTheSameAyah() {
        int[] at = Quran.position("40|3|5");
        assertEquals("the surah survives the page in front of it", 3, at[0]);
        assertEquals("and so does the ayah", 5, at[1]);
    }

    @Test public void theTextsOwnPlaceIsUnchanged() {
        int[] at = Quran.position("3|5");
        assertEquals("the surah", 3, at[0]);
        assertEquals("the ayah", 5, at[1]);
    }

    /** Nothing readable still means the first ayah, and a page number alone is not a place. */
    @Test public void nonsenseStillReadsAsTheFirstAyah() {
        assertEquals(1, Quran.position(null)[0]);
        assertEquals(1, Quran.position("")[0]);
        assertEquals(1, Quran.position("40|0|5")[0]);
    }
}
