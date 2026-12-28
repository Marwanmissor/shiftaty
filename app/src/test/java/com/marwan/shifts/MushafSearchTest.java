package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The search field answers on every tab of the index, not only on the surahs.
 *
 * Typing a name and switching to the juzs or the marks left the whole list on screen, which reads as a search that
 * found everything.
 */
public class MushafSearchTest {

    @Test public void aQueryAnswersOnEveryTab() {
        assertTrue("an empty field answers everything", MushafIndex.hits("الجزء ٣ · البقرة", ""));
        assertTrue("a name the row carries", MushafIndex.hits("الجزء ٣ · البقرة", "البقرة"));
        assertFalse("and nothing else", MushafIndex.hits("الجزء ٣ · البقرة", "الكهف"));
        assertTrue("a page number the row carries", MushafIndex.hits("صفحة ٤٢", "٤٢"));
    }
}
