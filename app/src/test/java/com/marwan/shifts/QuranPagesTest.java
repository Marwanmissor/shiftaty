package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * The mushaf's own places, read from Tanzil's metadata: 604 pages, 30 juzs, and where each surah and ayah sits in
 * them. These are the numbers the reader turns by, so they are tested on the real asset rather than on a stub.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class QuranPagesTest {

    static String meta() throws Exception { return QuranTest.asset(Quran.META_ASSET); }

    @Test public void theMetadataCarriesTheWholeMushaf() throws Exception {
        String xml = meta();
        List<Quran.Mark> pages = Quran.pages(xml), juzs = Quran.juzs(xml);
        assertEquals("604 pages of the Madinah mushaf", 604, pages.size());
        assertEquals("30 juzs", 30, juzs.size());
        assertEquals("the first page begins at the first ayah", 1, pages.get(0).surah);
        assertEquals(1, pages.get(0).ayah);
        // the last page carries the three short surahs that end the book, so it begins at Al-Ikhlas
        assertEquals("the last page begins at 112:1", 112, pages.get(pages.size() - 1).surah);
        assertEquals(1, pages.get(pages.size() - 1).ayah);
        assertEquals("the first juz begins at the first ayah", 1, juzs.get(0).surah);
        assertEquals(1, juzs.get(0).ayah);
    }

    @Test public void aPlaceIsFoundByTheLastOneThatBeginsAtOrBeforeIt() throws Exception {
        List<Quran.Mark> pages = Quran.pages(meta()), juzs = Quran.juzs(meta());
        assertEquals("the first ayah is on the first page", 1, Quran.pageOf(pages, 1, 1));
        assertEquals("Al-Baqarah begins on the second page", 2, Quran.pageOf(pages, 2, 1));
        // the page a place is on begins at or before it, and the next page begins after it
        for (int[] at : new int[][]{{2, 255}, {18, 1}, {36, 1}, {55, 1}, {114, 6}}) {
            int p = Quran.pageOf(pages, at[0], at[1]);
            int[] start = Quran.pageStart(pages, p);
            assertTrue("page " + p + " begins at or before " + at[0] + ":" + at[1],
                    start[0] < at[0] || (start[0] == at[0] && start[1] <= at[1]));
            if (p < 604) {
                int[] next = Quran.pageStart(pages, p + 1);
                assertTrue("and the next page begins after it",
                        next[0] > at[0] || (next[0] == at[0] && next[1] > at[1]));
            }
        }
        assertEquals("the third juz begins at Al-Baqarah 253", 3, Quran.juzOf(juzs, 2, 253));
        assertEquals("and the ayah before it is still in the second", 2, Quran.juzOf(juzs, 2, 252));
    }

    @Test public void aPageRangeEndsWhereTheNextPageBegins() throws Exception {
        List<Quran.Mark> pages = Quran.pages(meta());
        List<Quran.Surah> surahs = Quran.surahs(meta());
        int[] start = Quran.pageStart(pages, 3);
        int[] end = Quran.pageEnd(pages, surahs, 3);
        assertEquals("page 3 is Al-Baqarah's own", start[0], end[0]);
        assertTrue("and it ends before the next page begins", end[1] >= start[1]);
        int[] last = Quran.pageEnd(pages, surahs, 604);
        assertEquals("the last page ends at the last ayah of the book", 114, last[0]);
        assertEquals(6, last[1]);
    }

    @Test public void theIndexFindsASurahByNameInEitherLanguage() throws Exception {
        List<Quran.Surah> surahs = Quran.surahs(meta());
        assertEquals("114 surahs", 114, surahs.size());
        assertTrue("Al-Baqarah by its Arabic name", contains(Quran.search(surahs, "البقرة"), 2));
        assertTrue("by its transliteration", contains(Quran.search(surahs, "baqara"), 2));
        assertTrue("by its English name", contains(Quran.search(surahs, "the cave"), 18));
        assertTrue("by its number", contains(Quran.search(surahs, "18"), 18));
        assertTrue("with the harakat typed in", contains(Quran.search(surahs, "الكهف"), 18));
        assertFalse("and a name that is not there finds nothing", contains(Quran.search(surahs, "zzz"), 2));
        assertTrue("a Meccan surah knows it is one", surahs.get(17).meccan());
        assertFalse("and a Medinan one does not", surahs.get(1).meccan());
    }

    static boolean contains(List<Quran.Surah> list, int index) {
        for (Quran.Surah s : list) if (s.index == index) return true;
        return false;
    }
}
