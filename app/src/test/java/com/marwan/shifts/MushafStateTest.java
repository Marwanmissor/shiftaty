package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * The reader's memory: the page he stopped on, the size, the paper and the marks. All four live under the x_ keys the
 * backup already carries, and a place saved before the pages existed still opens on the right page.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MushafStateTest {

    static MushafState state() throws Exception {
        String xml = QuranTest.asset(Quran.META_ASSET);
        SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("mushaf-test", 0);
        sp.edit().clear().commit();
        return new MushafState(sp, Quran.pages(xml));
    }

    @Test public void aFreshInstallOpensOnTheFirstPage() throws Exception {
        MushafState s = state();
        assertEquals(1, s.page());
        assertEquals(1, s.place()[0]);
        assertEquals(1, s.place()[1]);
        assertEquals("the size he reads at by default", MushafState.SIZE_DEFAULT, s.size());
        assertEquals("and the paper a printed page sits on", MushafState.PAPER_WARM, s.paper());
        assertTrue("with nothing marked", s.marks().isEmpty());
    }

    @Test public void thePageHeStopsOnIsWhereHeComesBack() throws Exception {
        MushafState s = state();
        s.page(42);
        assertEquals(42, s.page());
        int[] at = s.place();
        int[] start = Quran.pageStart(Quran.pages(QuranTest.asset(Quran.META_ASSET)), 42);
        assertEquals("the place is the head of that page", start[0], at[0]);
        assertEquals(start[1], at[1]);
        s.page(0);
        assertEquals("a page before the book is the first page", 1, s.page());
        s.page(999);
        assertEquals("and a page past it is the last", Mushaf.PAGES, s.page());
    }

    @Test public void aPlaceSavedBeforeThePagesExistedStillOpensOnItsPage() throws Exception {
        SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("mushaf-test", 0);
        sp.edit().clear().putString(MushafState.KEY, Quran.store(2, 255)).commit();
        MushafState s = new MushafState(sp, Quran.pages(QuranTest.asset(Quran.META_ASSET)));
        int page = s.page();
        int[] start = Quran.pageStart(Quran.pages(QuranTest.asset(Quran.META_ASSET)), page);
        assertTrue("Al-Baqarah 255 is on the page he opens", start[0] == 2 && start[1] <= 255);
        assertEquals("and it is the page that holds it", Quran.pageOf(Quran.pages(QuranTest.asset(Quran.META_ASSET)), 2, 255), page);
    }

    @Test public void theSizeAndThePaperStayInsideWhatTheReaderOffers() throws Exception {
        MushafState s = state();
        s.size(40);
        assertEquals(MushafState.SIZE_MAX, s.size());
        s.size(2);
        assertEquals(MushafState.SIZE_MIN, s.size());
        s.size(26);
        assertEquals(26, s.size());
        s.paper(9);
        assertEquals(MushafState.PAPER_AMOLED, s.paper());
        s.paper(MushafState.PAPER_WARM);
        assertEquals(MushafState.PAPER_WARM, s.paper());
        // a file that holds nonsense reads as the default rather than as a crash
        s.page(1);
        RuntimeEnvironment.getApplication().getSharedPreferences("mushaf-test", 0)
                .edit().putString(MushafState.SIZE, "wide").commit();
        assertEquals(MushafState.SIZE_DEFAULT, s.size());
    }

    @Test public void marksAreKeptOnceEachInPageOrder() throws Exception {
        MushafState s = state();
        assertTrue("marking a page turns it on", s.toggleMark(42));
        assertTrue("and it is marked", s.marked(42));
        s.toggleMark(7);
        s.toggleMark(604);
        List<Integer> m = s.marks();
        assertEquals(3, m.size());
        assertEquals(Integer.valueOf(7), m.get(0));
        assertEquals(Integer.valueOf(604), m.get(2));
        assertFalse("marking again takes it off", s.toggleMark(42));
        assertFalse(s.marked(42));
        MushafState t = state();
        t.toggleMark(7);
        t.toggleMark(7);
        t.toggleMark(7);
        assertEquals("a page is marked once however often it is tapped", 1, t.marks().size());
        assertEquals(Integer.valueOf(7), t.marks().get(0));
    }

    @Test public void theCreditLineIsSaidOnceAndThenNeverAgain() throws Exception {
        MushafState s = state();
        assertFalse("a fresh reader has not shown it", s.creditSeen());
        s.creditSeen(true);
        assertTrue("and after it has, it stays said", s.creditSeen());
        // it lives under the x_ keys, so a restore on a new phone does not say it again to the same man
        assertTrue("it is one of the x_ keys the backup carries",
                BackupKeys.allowed(MushafState.CREDIT) && BackupKeys.type(MushafState.CREDIT) == 's');
    }
}
